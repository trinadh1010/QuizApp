package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.*;
import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Platform-level operations of the Super Administrator. */
@Service
public class SuperAdminService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired private OrganizationDao organizationDao;
    @Autowired private OrganizationVerificationDao verificationDao;
    @Autowired private UserDao userDao;
    @Autowired private MembershipService membershipService;
    @Autowired private NotificationService notificationService;
    @Autowired private Quizdao quizdao;
    @Autowired private Questiondao questiondao;
    @Autowired private QuizAttemptDao quizAttemptDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RefreshTokenService refreshTokenService;
    @Autowired private FileStorageService fileStorageService;
    @Autowired private AuditService auditService;

    // ---------- organizations ----------

    @Transactional(readOnly = true)
    public List<OrganizationSummary> listOrganizations(OrganizationStatus status, OrganizationKind kind) {
        List<Organization> organizations = status == null
                ? organizationDao.findAllByOrderByCreatedAtDesc()
                : organizationDao.findByStatusOrderByCreatedAtDesc(status);

        List<OrganizationSummary> result = new ArrayList<>();
        for (Organization organization : organizations) {
            if (kind != null && organization.getKind() != kind) {
                continue;
            }
            User admin = firstAdmin(organization.getId());
            result.add(new OrganizationSummary(
                    organization.getId(), organization.getOrgCode(), organization.getName(), organization.getType(),
                    organization.getStatus(), organization.getOfficialEmail(), organization.getCreatedAt(),
                    admin != null ? admin.getFullName() : null,
                    admin != null ? admin.getUsername() : null,
                    userDao.countByOrganizationIdAndRole(organization.getId(), Role.TEACHER),
                    userDao.countByOrganizationIdAndRole(organization.getId(), Role.STUDENT),
                    organization.getKind()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public OrganizationDetail getOrganization(Long id) {
        Organization organization = find(id);
        User admin = firstAdmin(id);
        OrganizationVerification verification = verificationDao
                .findFirstByOrganizationIdOrderBySubmittedAtDesc(id).orElse(null);

        return new OrganizationDetail(
                toResponse(organization),
                admin != null ? toAdminResponse(admin) : null,
                verification != null ? toVerificationInfo(verification) : null,
                userDao.countByOrganizationIdAndRole(id, Role.TEACHER),
                userDao.countByOrganizationIdAndRole(id, Role.STUDENT),
                quizdao.countByOrganizationId(id));
    }

    @Transactional
    public OrganizationResponse approve(Long id, String notes) {
        Organization organization = find(id);
        OrganizationVerification verification = pendingVerification(organization);

        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setOrgCode(generateUniqueCode());
        organization.setStatusReason(null);
        organization.setStatusChangedAt(LocalDateTime.now());
        organizationDao.save(organization);

        verification.setStatus(VerificationStatus.APPROVED);
        verification.setReviewedAt(LocalDateTime.now());
        verification.setReviewedBy(CurrentUser.get().getUsername());
        verification.setReviewNotes(blankToNull(notes));
        verificationDao.save(verification);

        // Only now can the organization administrator's account be used
        for (User admin : userDao.findByOrganizationIdAndRole(id, Role.ADMIN)) {
            admin.setActive(true);
            userDao.save(admin);
        }

        auditService.log("ORGANIZATION_APPROVED", "Organization", id, organization.getName() + " -> " + organization.getOrgCode());
        notificationService.notifyOwners(id, "ORG_APPROVED", "Your organization was approved",
                organization.getName() + " is now active. Your organization ID is " + organization.getOrgCode() + ".", "/");
        return toResponse(organization);
    }

    @Transactional
    public OrganizationResponse reject(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please give a reason for rejecting the request");
        }
        Organization organization = find(id);
        OrganizationVerification verification = pendingVerification(organization);

        organization.setStatus(OrganizationStatus.REJECTED);
        organization.setStatusReason(reason.trim());
        organization.setStatusChangedAt(LocalDateTime.now());
        organizationDao.save(organization);

        verification.setStatus(VerificationStatus.REJECTED);
        verification.setReviewedAt(LocalDateTime.now());
        verification.setReviewedBy(CurrentUser.get().getUsername());
        verification.setReviewNotes(reason.trim());
        verificationDao.save(verification);

        auditService.log("ORGANIZATION_REJECTED", "Organization", id, organization.getName() + ": " + reason.trim());
        return toResponse(organization);
    }

    /** action: "suspend", "activate" or "deactivate". */
    @Transactional
    public OrganizationResponse changeStatus(Long id, String action, String reason) {
        Organization organization = find(id);
        OrganizationStatus current = organization.getStatus();
        OrganizationStatus target;

        switch (action) {
            case "suspend":
                requireReason(reason);
                if (current != OrganizationStatus.ACTIVE) {
                    throw conflict("Only an active organization can be suspended");
                }
                target = OrganizationStatus.SUSPENDED;
                break;
            case "deactivate":
                requireReason(reason);
                if (current != OrganizationStatus.ACTIVE && current != OrganizationStatus.SUSPENDED) {
                    throw conflict("Only an active or suspended organization can be deactivated");
                }
                target = OrganizationStatus.DEACTIVATED;
                break;
            case "activate":
                if (current != OrganizationStatus.SUSPENDED && current != OrganizationStatus.DEACTIVATED) {
                    throw conflict("Only a suspended or deactivated organization can be activated");
                }
                target = OrganizationStatus.ACTIVE;
                break;
            default:
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown action");
        }

        organization.setStatus(target);
        organization.setStatusReason(target == OrganizationStatus.ACTIVE ? null : reason.trim());
        organization.setStatusChangedAt(LocalDateTime.now());
        organizationDao.save(organization);

        auditService.log("ORGANIZATION_" + target.name(), "Organization", id,
                organization.getName() + (reason != null && !reason.isBlank() ? ": " + reason.trim() : ""));
        return toResponse(organization);
    }

    /** Streams one uploaded verification document. Only the Super Administrator can call this. */
    @Transactional(readOnly = true)
    public Resource loadDocument(Long organizationId, Long documentId, String[] metadataOut) {
        OrganizationVerification verification = verificationDao
                .findFirstByOrganizationIdOrderBySubmittedAtDesc(organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));

        VerificationDocument document = verification.getDocuments().stream()
                .filter(d -> d.getId().equals(documentId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));

        Path path = fileStorageService.resolve(document.getStoredFileName());
        if (!Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The stored file is missing");
        }
        metadataOut[0] = document.getContentType();
        metadataOut[1] = document.getOriginalFileName();

        auditService.log("DOCUMENT_VIEWED", "Organization", organizationId,
                document.getDocumentType() + " " + document.getOriginalFileName());
        return new FileSystemResource(path);
    }

    // ---------- organization administrators ----------

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listAdmins() {
        List<AdminUserResponse> result = new ArrayList<>();
        for (User admin : userDao.findByRole(Role.ADMIN)) {
            result.add(toAdminResponse(admin));
        }
        for (User tutor : userDao.findByRole(Role.TUTOR)) {
            result.add(toAdminResponse(tutor));
        }
        return result;
    }

    @Transactional
    public AdminUserResponse setAdminActive(Long userId, boolean active) {
        User admin = findAdmin(userId);
        admin.setActive(active);
        userDao.save(admin);
        if (!active) {
            refreshTokenService.revokeAllForUser(admin.getId());
        }
        auditService.log(active ? "ADMIN_ACTIVATED" : "ADMIN_DEACTIVATED", "User", userId, admin.getUsername());
        return toAdminResponse(admin);
    }

    @Transactional
    public void resetAdminPassword(Long userId, String newPassword) {
        User admin = findAdmin(userId);
        admin.setPassword(passwordEncoder.encode(newPassword));
        userDao.save(admin);
        refreshTokenService.revokeAllForUser(admin.getId());
        auditService.log("ADMIN_PASSWORD_RESET", "User", userId, admin.getUsername());
    }

    // ---------- statistics ----------

    @Transactional(readOnly = true)
    public PlatformStats stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        long total = 0;
        for (OrganizationStatus status : OrganizationStatus.values()) {
            long count = organizationDao.countByStatus(status);
            byStatus.put(status.name(), count);
            total += count;
        }
        return new PlatformStats(byStatus, total,
                userDao.countByRole(Role.ADMIN) + userDao.countByRole(Role.TUTOR), userDao.countByRole(Role.TEACHER), userDao.countByRole(Role.STUDENT),
                quizdao.count(), questiondao.count(), quizAttemptDao.count());
    }

    public List<AuditLog> auditLogs() {
        return auditService.platformLogs();
    }

    // ---------- helpers ----------

    private Organization find(Long id) {
        return organizationDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    private OrganizationVerification pendingVerification(Organization organization) {
        if (organization.getStatus() != OrganizationStatus.PENDING) {
            throw conflict("This request has already been reviewed");
        }
        OrganizationVerification verification = verificationDao
                .findFirstByOrganizationIdOrderBySubmittedAtDesc(organization.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verification request not found"));
        if (verification.getStatus() != VerificationStatus.PENDING) {
            throw conflict("This request has already been reviewed");
        }
        return verification;
    }

    private User firstAdmin(Long organizationId) {
        List<User> admins = userDao.findByOrganizationIdAndRoleIn(organizationId, List.of(Role.ADMIN, Role.TUTOR));
        return admins.isEmpty() ? null : admins.get(0);
    }

    private User findAdmin(Long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Administrator not found"));
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.TUTOR) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Administrator not found");
        }
        return user;
    }

    private String generateUniqueCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder("ORG-");
            for (int i = 0; i < 8; i++) {
                builder.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            code = builder.toString();
        } while (organizationDao.existsByOrgCode(code));
        return code;
    }

    private void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please give a reason");
        }
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static OrganizationResponse toResponse(Organization o) {
        return new OrganizationResponse(o.getId(), o.getOrgCode(), o.getName(), o.getType(), o.getStatus(),
                o.getOfficialEmail(), o.getContactNumber(), o.getAddress(), o.getStatusReason(), o.getCreatedAt(),
                o.getKind(), o.isRecruiting(), o.isAutoApprove());
    }

    private AdminUserResponse toAdminResponse(User admin) {
        Organization organization = membershipService.firstOrganizationOf(admin.getId());
        return new AdminUserResponse(admin.getId(), admin.getUsername(), admin.getFullName(), admin.getEmail(),
                admin.isActive(),
                organization != null ? organization.getId() : null,
                organization != null ? organization.getName() : null,
                organization != null ? organization.getStatus() : null);
    }

    private VerificationInfo toVerificationInfo(OrganizationVerification v) {
        List<DocumentInfo> documents = new ArrayList<>();
        for (VerificationDocument d : v.getDocuments()) {
            documents.add(new DocumentInfo(d.getId(), d.getDocumentType(), d.getOriginalFileName(),
                    d.getContentType(), d.getSizeBytes(), d.getUploadedAt()));
        }
        return new VerificationInfo(v.getId(), v.getStatus(), v.getApplicantFullName(), v.getApplicantDesignation(),
                v.getVerificationProvider(), v.getProviderResult(), v.getSubmittedAt(), v.getReviewedAt(),
                v.getReviewedBy(), v.getReviewNotes(), documents);
    }
}
