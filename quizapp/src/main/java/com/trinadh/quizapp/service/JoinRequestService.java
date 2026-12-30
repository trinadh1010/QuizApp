package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.*;
import com.trinadh.quizapp.dto.JoinRequestCreate;
import com.trinadh.quizapp.dto.JoinRequestResponse;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Join requests: a teacher or student asks to join an organization or group, the owner decides.
 * Job applications are join requests that point to a job posting.
 */
@Service
public class JoinRequestService {

    static final int MAX_PENDING_PER_USER = 10;
    static final int REJECTION_COOLDOWN_DAYS = 14;

    @Autowired private JoinRequestDao requestDao;
    @Autowired private OrganizationDao organizationDao;
    @Autowired private UserDao userDao;
    @Autowired private MembershipDao membershipDao;
    @Autowired private MembershipService membershipService;
    @Autowired private JobPostingDao postingDao;
    @Autowired private TeacherDocumentDao documentDao;
    @Autowired private NotificationService notificationService;
    @Autowired private AuditService auditService;

    // ---------- applicant side ----------

    @Transactional
    public JoinRequestResponse create(JoinRequestCreate request) {
        var current = CurrentUser.get();
        User user = userDao.findById(current.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));
        if (user.getRole() != Role.TEACHER && user.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers and students can send join requests");
        }

        JobPosting posting = null;
        Organization organization;
        if (request.jobPostingId() != null) {
            if (user.getRole() != Role.TEACHER) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers can apply for jobs");
            }
            posting = postingDao.findById(request.jobPostingId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This job is not available"));
            organization = organizationDao.findById(posting.getOrganizationId()).orElse(null);
            if (organization == null || !isVisibleJob(posting, organization)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This job is not available");
            }
        } else {
            String code = request.code() == null ? "" : request.code().trim();
            if (code.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter an organization ID or group code");
            }
            organization = organizationDao.findByOrgCodeIgnoreCase(code)
                    .filter(o -> o.getStatus() == OrganizationStatus.ACTIVE)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No active organization or group matches this code"));
        }

        Long orgId = organization.getId();
        if (membershipDao.existsByUserIdAndOrganizationId(user.getId(), orgId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already belong to " + organization.getName());
        }
        if (requestDao.existsByOrganizationIdAndUserIdAndStatus(orgId, user.getId(), JoinRequestStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have a request waiting at " + organization.getName());
        }
        if (requestDao.countByUserIdAndStatus(user.getId(), JoinRequestStatus.PENDING) >= MAX_PENDING_PER_USER) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "You have too many requests waiting. Withdraw some or wait for answers.");
        }
        requestDao.findFirstByOrganizationIdAndUserIdAndStatusOrderByDecidedAtDesc(orgId, user.getId(), JoinRequestStatus.REJECTED)
                .filter(r -> r.getDecidedAt() != null
                        && r.getDecidedAt().isAfter(LocalDateTime.now().minusDays(REJECTION_COOLDOWN_DAYS)))
                .ifPresent(r -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Your last request to " + organization.getName() + " was declined. You can ask again after "
                                    + REJECTION_COOLDOWN_DAYS + " days.");
                });

        if (user.getRole() == Role.TEACHER) {
            if (organization.getKind() != OrganizationKind.INSTITUTION) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Private groups have no teachers: the tutor teaches the group. Teachers can join institutions.");
            }
            if (documentDao.countByUserId(user.getId()) == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Upload at least one certificate or qualification document on your profile first");
            }
        }

        JoinRequest joinRequest = new JoinRequest();
        joinRequest.setOrganizationId(orgId);
        joinRequest.setUserId(user.getId());
        joinRequest.setRequesterRole(user.getRole());
        joinRequest.setJobPostingId(posting == null ? null : posting.getId());
        joinRequest.setMessage(request.message() == null || request.message().isBlank() ? null : request.message().trim());

        boolean instantJoin = user.getRole() == Role.STUDENT
                && organization.getKind() == OrganizationKind.GROUP && organization.isAutoApprove();
        if (instantJoin) {
            joinRequest.setStatus(JoinRequestStatus.ACCEPTED);
            joinRequest.setDecidedAt(LocalDateTime.now());
            joinRequest.setDecidedBy("auto");
            joinRequest.setDecisionReason("Joined with the group code");
            requestDao.save(joinRequest);
            membershipService.add(user.getId(), orgId, null);
            notificationService.notifyOwners(orgId, "STUDENT_JOINED", "New student in " + organization.getName(),
                    displayName(user) + " joined with your group code.", "/students");
        } else {
            requestDao.save(joinRequest);
            String what = posting != null ? "applied for \"" + posting.getTitle() + "\""
                    : "asked to join " + organization.getName();
            notificationService.notifyOwners(orgId, "JOIN_REQUEST",
                    posting != null ? "New job application" : "New " + user.getRole().name().toLowerCase() + " request",
                    displayName(user) + " has " + what + ".", "/requests");
        }
        auditService.logAs(user.getUsername(), user.getRole().name(), orgId, "JOIN_REQUEST_SENT", "Organization",
                orgId, organization.getName());
        return toResponse(joinRequest);
    }

    @Transactional(readOnly = true)
    public List<JoinRequestResponse> mine() {
        List<JoinRequestResponse> result = new ArrayList<>();
        for (JoinRequest r : requestDao.findByUserIdOrderByCreatedAtDesc(CurrentUser.get().getId())) {
            result.add(toResponse(r));
        }
        return result;
    }

    @Transactional
    public void withdraw(Long id) {
        JoinRequest r = requestDao.findByIdAndUserId(id, CurrentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        if (r.getStatus() != JoinRequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been answered");
        }
        r.setStatus(JoinRequestStatus.WITHDRAWN);
        r.setDecidedAt(LocalDateTime.now());
        requestDao.save(r);
    }

    // ---------- owner side ----------

    /** status and role are optional filters. */
    @Transactional(readOnly = true)
    public List<JoinRequestResponse> listForOwner(JoinRequestStatus status, Role role) {
        Long orgId = CurrentUser.organizationId();
        List<JoinRequest> all = status == null
                ? requestDao.findByOrganizationIdOrderByCreatedAtDesc(orgId)
                : requestDao.findByOrganizationIdAndStatusOrderByCreatedAtDesc(orgId, status);
        List<JoinRequestResponse> result = new ArrayList<>();
        for (JoinRequest r : all) {
            if (role == null || r.getRequesterRole() == role) {
                result.add(toResponse(r));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return requestDao.countByOrganizationIdAndStatus(CurrentUser.organizationId(), JoinRequestStatus.PENDING);
    }

    @Transactional
    public JoinRequestResponse accept(Long id) {
        JoinRequest r = pendingOfOwner(id);
        Organization organization = organizationDao.findById(r.getOrganizationId()).orElseThrow();
        User applicant = userDao.findById(r.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found"));

        // Re-check: groups hold students only
        if (applicant.getRole() == Role.TEACHER && organization.getKind() != OrganizationKind.INSTITUTION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A private group has only students");
        }
        membershipService.add(applicant.getId(), organization.getId(),
                applicant.getRole() == Role.TEACHER ? MembershipService.DEFAULT_TEACHER_PERMISSIONS : null);

        r.setStatus(JoinRequestStatus.ACCEPTED);
        r.setDecidedAt(LocalDateTime.now());
        r.setDecidedBy(CurrentUser.get().getUsername());
        requestDao.save(r);

        notificationService.notify(applicant.getId(), "REQUEST_ACCEPTED", "Request accepted",
                "You are now a member of " + organization.getName() + ".", "/");
        auditService.log("JOIN_REQUEST_ACCEPTED", "User", applicant.getId(), applicant.getUsername());
        return toResponse(r);
    }

    @Transactional
    public JoinRequestResponse reject(Long id, String reason) {
        JoinRequest r = pendingOfOwner(id);
        reject(r, reason);
        return toResponse(r);
    }

    /** Used by "close posting": rejects one pending request and tells the applicant. */
    @Transactional
    public void reject(JoinRequest r, String reason) {
        Organization organization = organizationDao.findById(r.getOrganizationId()).orElseThrow();
        r.setStatus(JoinRequestStatus.REJECTED);
        r.setDecidedAt(LocalDateTime.now());
        r.setDecidedBy(CurrentUser.get().getUsername());
        r.setDecisionReason(reason == null || reason.isBlank() ? null : reason.trim());
        requestDao.save(r);
        notificationService.notify(r.getUserId(), "REQUEST_REJECTED", "Request declined",
                organization.getName() + " did not accept your request."
                        + (r.getDecisionReason() == null ? "" : " Reason: " + r.getDecisionReason()), "/my-requests");
        auditService.log("JOIN_REQUEST_REJECTED", "User", r.getUserId(), null);
    }

    private JoinRequest pendingOfOwner(Long id) {
        JoinRequest r = requestDao.findByIdAndOrganizationId(id, CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        if (r.getStatus() != JoinRequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been answered");
        }
        return r;
    }

    // ---------- shared ----------

    /** A posting teachers may see and apply to. */
    static boolean isVisibleJob(JobPosting posting, Organization organization) {
        return posting.getStatus() == JobPostingStatus.OPEN
                && organization.getStatus() == OrganizationStatus.ACTIVE
                && organization.getKind() == OrganizationKind.INSTITUTION
                && organization.isRecruiting()
                && (posting.getDeadline() == null || !posting.getDeadline().isBefore(LocalDate.now()));
    }

    private JoinRequestResponse toResponse(JoinRequest r) {
        Organization organization = organizationDao.findById(r.getOrganizationId()).orElse(null);
        User user = userDao.findById(r.getUserId()).orElse(null);
        String jobTitle = r.getJobPostingId() == null ? null
                : postingDao.findById(r.getJobPostingId()).map(JobPosting::getTitle).orElse(null);
        return new JoinRequestResponse(r.getId(), r.getOrganizationId(),
                organization == null ? null : organization.getName(),
                organization == null ? null : organization.getKind(),
                r.getUserId(), user == null ? null : user.getUsername(), user == null ? null : user.getFullName(),
                user == null ? null : user.getEmail(), r.getRequesterRole(), r.getJobPostingId(), jobTitle,
                r.getMessage(), r.getStatus(), r.getDecisionReason(), r.getCreatedAt(), r.getDecidedAt(),
                documentDao.countByUserId(r.getUserId()));
    }

    private String displayName(User user) {
        return user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getUsername();
    }
}
