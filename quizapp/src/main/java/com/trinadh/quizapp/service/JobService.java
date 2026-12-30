package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.*;
import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Teacher recruitment: the owner switches recruiting on or off and publishes postings; teachers browse them. */
@Service
public class JobService {

    @Autowired private OrganizationDao organizationDao;
    @Autowired private JobPostingDao postingDao;
    @Autowired private JoinRequestDao requestDao;
    @Autowired private JoinRequestService joinRequestService;
    @Autowired private AuditService auditService;

    // ---------- owner ----------

    @Transactional(readOnly = true)
    public RecruitmentStatus status() {
        Organization o = institution();
        return new RecruitmentStatus(o.isRecruiting(),
                postingDao.countByOrganizationIdAndStatus(o.getId(), JobPostingStatus.OPEN));
    }

    @Transactional
    public RecruitmentStatus setRecruiting(boolean enabled) {
        Organization o = institution();
        o.setRecruiting(enabled);
        organizationDao.save(o);
        auditService.log(enabled ? "RECRUITMENT_ENABLED" : "RECRUITMENT_DISABLED", "Organization", o.getId(), o.getName());
        return status();
    }

    @Transactional(readOnly = true)
    public List<JobPostingResponse> postings() {
        Organization o = institution();
        List<JobPostingResponse> result = new ArrayList<>();
        for (JobPosting p : postingDao.findByOrganizationIdOrderByCreatedAtDesc(o.getId())) {
            result.add(toResponse(p));
        }
        return result;
    }

    @Transactional
    public JobPostingResponse create(JobPostingRequest request) {
        Organization o = institution();
        JobPosting p = new JobPosting();
        p.setOrganizationId(o.getId());
        apply(p, request);
        postingDao.save(p);
        auditService.log("JOB_POSTED", "JobPosting", p.getId(), p.getTitle());
        return toResponse(p);
    }

    @Transactional
    public JobPostingResponse update(Long id, JobPostingRequest request) {
        JobPosting p = find(id);
        apply(p, request);
        postingDao.save(p);
        return toResponse(p);
    }

    @Transactional
    public JobPostingResponse reopen(Long id) {
        JobPosting p = find(id);
        p.setStatus(JobPostingStatus.OPEN);
        postingDao.save(p);
        return toResponse(p);
    }

    /** Closes the posting. With rejectRemaining, every application that is still waiting is declined. */
    @Transactional
    public JobPostingResponse close(Long id, ClosePostingRequest request) {
        JobPosting p = find(id);
        p.setStatus(JobPostingStatus.CLOSED);
        postingDao.save(p);
        if (request != null && request.rejectRemaining()) {
            String reason = request.reason() == null || request.reason().isBlank()
                    ? "The position has been filled." : request.reason();
            for (JoinRequest r : requestDao.findByJobPostingIdAndStatus(p.getId(), JoinRequestStatus.PENDING)) {
                joinRequestService.reject(r, reason);
            }
        }
        auditService.log("JOB_CLOSED", "JobPosting", p.getId(), p.getTitle());
        return toResponse(p);
    }

    // ---------- teachers looking for a job ----------

    @Transactional(readOnly = true)
    public List<PublicJobResponse> openJobs(String search) {
        Long userId = CurrentUser.get().getId();
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<PublicJobResponse> result = new ArrayList<>();
        for (JobPosting p : postingDao.findByStatusOrderByCreatedAtDesc(JobPostingStatus.OPEN)) {
            Organization o = organizationDao.findById(p.getOrganizationId()).orElse(null);
            if (o == null || !JoinRequestService.isVisibleJob(p, o)) {
                continue;
            }
            String haystack = (p.getTitle() + " " + nz(p.getSubject()) + " " + o.getName() + " " + nz(o.getAddress()))
                    .toLowerCase(Locale.ROOT);
            if (!needle.isEmpty() && !haystack.contains(needle)) {
                continue;
            }
            boolean applied = requestDao.existsByOrganizationIdAndUserIdAndStatus(o.getId(), userId, JoinRequestStatus.PENDING);
            result.add(new PublicJobResponse(p.getId(), p.getTitle(), p.getSubject(), p.getDescription(),
                    p.getOpenings(), p.getDeadline(), o.getId(), o.getName(), o.getType(), o.getAddress(), applied));
        }
        return result;
    }

    // ---------- helpers ----------

    /** The owner's institution. Only an institution owner (ADMIN) may recruit. */
    private Organization institution() {
        Organization o = organizationDao.findById(CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        if (o.getKind() != OrganizationKind.INSTITUTION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only institutions can recruit teachers");
        }
        return o;
    }

    private JobPosting find(Long id) {
        Organization o = institution();
        return postingDao.findByIdAndOrganizationId(id, o.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Posting not found"));
    }

    private void apply(JobPosting p, JobPostingRequest request) {
        if (request.deadline() != null && request.deadline().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The deadline is in the past");
        }
        p.setTitle(request.title().trim());
        p.setSubject(blank(request.subject()));
        p.setDescription(blank(request.description()));
        p.setOpenings(request.openings());
        p.setDeadline(request.deadline());
    }

    private JobPostingResponse toResponse(JobPosting p) {
        return new JobPostingResponse(p.getId(), p.getTitle(), p.getSubject(), p.getDescription(), p.getOpenings(),
                p.getDeadline(), p.getStatus(), p.getCreatedAt(),
                requestDao.countByJobPostingIdAndStatus(p.getId(), JoinRequestStatus.PENDING),
                requestDao.countByJobPostingId(p.getId()));
    }

    private String blank(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private String nz(String v) {
        return v == null ? "" : v;
    }
}
