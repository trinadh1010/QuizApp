package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dao.OrganizationVerificationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.OrganizationRegistrationRequest;
import com.trinadh.quizapp.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/**
 * Public organization registration.
 *
 * Creates the organization (PENDING), its administrator account (NOT active yet) and the verification
 * request with the uploaded documents. Nothing is usable until the Super Administrator approves.
 */
@Service
public class OrganizationRegistrationService {

    @Autowired
    private OrganizationDao organizationDao;

    @Autowired
    private OrganizationVerificationDao verificationDao;

    @Autowired
    private UserDao userDao;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private OrganizationVerificationProvider verificationProvider;

    @Autowired
    private AuditService auditService;

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private NotificationService notificationService;

    @Transactional
    public Organization register(OrganizationRegistrationRequest request) {

        String email = request.getOfficialEmail().trim();
        String username = request.getAdminUsername().trim();

        if (organizationDao.existsByOfficialEmailIgnoreCaseAndStatusNot(email, OrganizationStatus.REJECTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An organization with this official email is already registered");
        }
        if (userDao.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken");
        }

        // Check every file BEFORE anything is written
        fileStorageService.validate(request.getIdProof(), "ID proof");
        fileStorageService.validate(request.getAuthorizationLetter(), "Authorization letter");
        if (request.getOrganizationCertificate() != null && !request.getOrganizationCertificate().isEmpty()) {
            fileStorageService.validate(request.getOrganizationCertificate(), "Organization certificate");
        }
        if (request.getOtherDocument() != null && !request.getOtherDocument().isEmpty()) {
            fileStorageService.validate(request.getOtherDocument(), "Other document");
        }

        Organization organization = new Organization();
        organization.setName(request.getOrganizationName().trim());
        organization.setType(request.getOrganizationType());
        organization.setOfficialEmail(email);
        organization.setContactNumber(request.getContactNumber().trim());
        organization.setAddress(request.getAddress().trim());
        organization.setStatus(OrganizationStatus.PENDING);
        organization = organizationDao.save(organization);

        // The administrator account exists but cannot be used until the organization is approved
        User admin = new User();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(request.getAdminPassword()));
        admin.setRole(Role.ADMIN);
        admin.setFullName(request.getAdminFullName().trim());
        admin.setEmail(email);
        admin.setActive(false);
        userDao.save(admin);
        membershipService.add(admin.getId(), organization.getId(), null);

        OrganizationVerification verification = new OrganizationVerification();
        verification.setOrganization(organization);
        verification.setStatus(VerificationStatus.PENDING);
        verification.setApplicantFullName(request.getAdminFullName().trim());
        verification.setApplicantDesignation(request.getAdminDesignation().trim());

        OrganizationVerificationProvider.VerificationOutcome outcome =
                verificationProvider.verify(organization, verification);
        verification.setVerificationProvider(verificationProvider.name());
        verification.setProviderResult(outcome.summary());

        List<String> storedNames = new ArrayList<>();
        try {
            addDocument(verification, storedNames, request.getIdProof(), DocumentType.ID_PROOF, "ID proof");
            addDocument(verification, storedNames, request.getAuthorizationLetter(),
                    DocumentType.AUTHORIZATION_LETTER, "Authorization letter");
            if (request.getOrganizationCertificate() != null && !request.getOrganizationCertificate().isEmpty()) {
                addDocument(verification, storedNames, request.getOrganizationCertificate(),
                        DocumentType.ORGANIZATION_CERTIFICATE, "Organization certificate");
            }
            if (request.getOtherDocument() != null && !request.getOtherDocument().isEmpty()) {
                addDocument(verification, storedNames, request.getOtherDocument(), DocumentType.OTHER, "Other document");
            }
            verificationDao.save(verification);
        } catch (RuntimeException e) {
            // The database work is rolled back; remove the files that were already written
            for (String storedName : storedNames) {
                fileStorageService.deleteQuietly(storedName);
            }
            throw e;
        }

        auditService.logAs(username, Role.ADMIN.name(), organization.getId(), "ORGANIZATION_REGISTERED",
                "Organization", organization.getId(), organization.getName());
        notificationService.notifySuperAdmins("ORG_REGISTERED", "New organization waiting for review",
                organization.getName() + " has asked to join the platform.", "/platform/organizations/" + organization.getId());
        return organization;
    }

    private void addDocument(OrganizationVerification verification, List<String> storedNames,
                             org.springframework.web.multipart.MultipartFile file,
                             DocumentType type, String label) {
        FileStorageService.StoredFile stored = fileStorageService.store(file, label);
        storedNames.add(stored.storedName());

        VerificationDocument document = new VerificationDocument();
        document.setVerification(verification);
        document.setDocumentType(type);
        document.setOriginalFileName(stored.originalName());
        document.setStoredFileName(stored.storedName());
        document.setContentType(stored.contentType());
        document.setSizeBytes(stored.size());
        verification.getDocuments().add(document);
    }
}
