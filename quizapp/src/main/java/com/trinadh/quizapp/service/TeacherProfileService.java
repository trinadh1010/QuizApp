package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.*;
import com.trinadh.quizapp.dto.ProfileRequest;
import com.trinadh.quizapp.dto.ProfileResponse;
import com.trinadh.quizapp.dto.TeacherDocumentInfo;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A teacher's profile and certificates, and the owner's controlled access to them. */
@Service
public class TeacherProfileService {

    static final int MAX_DOCUMENTS = 10;

    @Autowired private TeacherProfileDao profileDao;
    @Autowired private TeacherDocumentDao documentDao;
    @Autowired private UserDao userDao;
    @Autowired private MembershipDao membershipDao;
    @Autowired private JoinRequestDao joinRequestDao;
    @Autowired private FileStorageService fileStorageService;
    @Autowired private AuditService auditService;

    // ---------- the teacher's own profile ----------

    @Transactional(readOnly = true)
    public ProfileResponse mine() {
        return build(CurrentUser.get().getId());
    }

    @Transactional
    public ProfileResponse update(ProfileRequest request) {
        Long userId = CurrentUser.get().getId();
        TeacherProfile profile = profileDao.findByUserId(userId).orElseGet(() -> {
            TeacherProfile p = new TeacherProfile();
            p.setUserId(userId);
            return p;
        });
        profile.setQualification(blankToNull(request.qualification()));
        profile.setExperienceYears(request.experienceYears());
        profile.setSubjects(blankToNull(request.subjects()));
        profile.setBio(blankToNull(request.bio()));
        profile.setPhone(blankToNull(request.phone()));
        profile.setUpdatedAt(LocalDateTime.now());
        profileDao.save(profile);
        return build(userId);
    }

    @Transactional
    public ProfileResponse addDocument(TeacherDocumentType type, String title, MultipartFile file) {
        Long userId = CurrentUser.get().getId();
        if (documentDao.countByUserId(userId) >= MAX_DOCUMENTS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can keep at most " + MAX_DOCUMENTS + " documents. Delete an old one first.");
        }
        FileStorageService.StoredFile stored = fileStorageService.store(file, "Document");
        try {
            TeacherDocument document = new TeacherDocument();
            document.setUserId(userId);
            document.setDocumentType(type == null ? TeacherDocumentType.CERTIFICATE : type);
            document.setTitle(title == null || title.isBlank() ? stored.originalName()
                    : (title.trim().length() > 120 ? title.trim().substring(0, 120) : title.trim()));
            document.setOriginalFileName(stored.originalName());
            document.setStoredFileName(stored.storedName());
            document.setContentType(stored.contentType());
            document.setSizeBytes(stored.size());
            documentDao.save(document);
        } catch (RuntimeException e) {
            fileStorageService.deleteQuietly(stored.storedName());
            throw e;
        }
        auditService.log("TEACHER_DOCUMENT_UPLOADED", "User", userId, stored.originalName());
        return build(userId);
    }

    @Transactional
    public ProfileResponse deleteDocument(Long documentId) {
        Long userId = CurrentUser.get().getId();
        TeacherDocument document = documentDao.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        if (joinRequestDao.countByUserIdAndStatus(userId, JoinRequestStatus.PENDING) > 0
                && documentDao.countByUserId(userId) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have requests waiting for review. Withdraw them first, or upload another document before deleting this one.");
        }
        documentDao.delete(document);
        fileStorageService.deleteQuietly(document.getStoredFileName());
        return build(userId);
    }

    @Transactional(readOnly = true)
    public Resource loadMine(Long documentId, String[] metadataOut) {
        TeacherDocument document = documentDao.findByIdAndUserId(documentId, CurrentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        return open(document, metadataOut);
    }

    // ---------- the owner's view ----------

    /**
     * An owner may look at a teacher's profile and certificates only while the teacher is a member of the
     * owner's organization or has a request / application waiting or accepted there.
     */
    @Transactional(readOnly = true)
    public ProfileResponse forOwner(Long teacherId) {
        assertOwnerMayView(teacherId);
        return build(teacherId);
    }

    @Transactional(readOnly = true)
    public Resource loadForOwner(Long teacherId, Long documentId, String[] metadataOut) {
        assertOwnerMayView(teacherId);
        TeacherDocument document = documentDao.findByIdAndUserId(documentId, teacherId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        auditService.log("TEACHER_DOCUMENT_VIEWED", "User", teacherId, document.getDocumentType() + " " + document.getOriginalFileName());
        return open(document, metadataOut);
    }

    private void assertOwnerMayView(Long teacherId) {
        Long organizationId = CurrentUser.organizationId();
        User teacher = userDao.findById(teacherId).orElse(null);
        boolean allowed = teacher != null && teacher.getRole() == Role.TEACHER
                && (membershipDao.existsByUserIdAndOrganizationId(teacherId, organizationId)
                || joinRequestDao.existsByOrganizationIdAndUserIdAndStatusIn(organizationId, teacherId,
                List.of(JoinRequestStatus.PENDING, JoinRequestStatus.ACCEPTED)));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher not found");
        }
    }

    // ---------- helpers ----------

    public ProfileResponse build(Long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        TeacherProfile profile = profileDao.findByUserId(userId).orElse(null);
        List<TeacherDocumentInfo> documents = new ArrayList<>();
        for (TeacherDocument d : documentDao.findByUserIdOrderByUploadedAtDesc(userId)) {
            documents.add(new TeacherDocumentInfo(d.getId(), d.getDocumentType(), d.getTitle(),
                    d.getOriginalFileName(), d.getContentType(), d.getSizeBytes(), d.getUploadedAt()));
        }
        return new ProfileResponse(userId, user.getFullName(), user.getEmail(),
                profile == null ? null : profile.getQualification(),
                profile == null ? null : profile.getExperienceYears(),
                profile == null ? null : profile.getSubjects(),
                profile == null ? null : profile.getBio(),
                profile == null ? null : profile.getPhone(),
                documents);
    }

    private Resource open(TeacherDocument document, String[] metadataOut) {
        Path path = fileStorageService.resolve(document.getStoredFileName());
        if (!Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The stored file is missing");
        }
        metadataOut[0] = document.getContentType();
        metadataOut[1] = document.getOriginalFileName();
        return new FileSystemResource(path);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
