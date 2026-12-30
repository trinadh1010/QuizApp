package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.JoinRequestStatus;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.service.JobService;
import com.trinadh.quizapp.service.JoinRequestService;
import com.trinadh.quizapp.service.TeacherProfileService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Owner area, part 2: join requests, applicants' profiles and certificates, recruitment.
 * The /Admin/** prefix already allows owners only (ADMIN, TUTOR); recruitment is further limited to ADMIN.
 */
@RestController
@RequestMapping("/Admin")
public class OwnerController {

    @Autowired private JoinRequestService requests;
    @Autowired private TeacherProfileService profiles;
    @Autowired private JobService jobs;

    // ---------- join requests ----------

    @GetMapping("/requests")
    public List<JoinRequestResponse> list(@RequestParam(required = false) JoinRequestStatus status,
                                          @RequestParam(required = false) Role role) {
        return requests.listForOwner(status, role);
    }

    @GetMapping("/requests/pending-count")
    public Map<String, Long> pendingCount() {
        return Map.of("count", requests.pendingCount());
    }

    @PostMapping("/requests/{id}/accept")
    public JoinRequestResponse accept(@PathVariable Long id) {
        return requests.accept(id);
    }

    @PostMapping("/requests/{id}/reject")
    public JoinRequestResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) ReasonRequest body) {
        return requests.reject(id, body == null ? null : body.reason());
    }

    // ---------- a teacher's profile and certificates ----------

    @GetMapping("/teachers/{userId}/profile")
    public ProfileResponse profile(@PathVariable Long userId) {
        return profiles.forOwner(userId);
    }

    @GetMapping("/teachers/{userId}/documents/{documentId}")
    public ResponseEntity<Resource> document(@PathVariable Long userId, @PathVariable Long documentId) {
        String[] metadata = new String[2];
        Resource resource = profiles.loadForOwner(userId, documentId, metadata);
        return FileResponses.download(resource, metadata);
    }

    // ---------- recruitment (institution owners only) ----------

    @GetMapping("/recruitment")
    @PreAuthorize("hasRole('ADMIN')")
    public RecruitmentStatus recruitment() {
        return jobs.status();
    }

    @PutMapping("/recruitment")
    @PreAuthorize("hasRole('ADMIN')")
    public RecruitmentStatus setRecruitment(@Valid @RequestBody RecruitmentRequest request) {
        return jobs.setRecruiting(request.enabled());
    }

    @GetMapping("/postings")
    @PreAuthorize("hasRole('ADMIN')")
    public List<JobPostingResponse> postings() {
        return jobs.postings();
    }

    @PostMapping("/postings")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public JobPostingResponse createPosting(@Valid @RequestBody JobPostingRequest request) {
        return jobs.create(request);
    }

    @PutMapping("/postings/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public JobPostingResponse updatePosting(@PathVariable Long id, @Valid @RequestBody JobPostingRequest request) {
        return jobs.update(id, request);
    }

    @PostMapping("/postings/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    public JobPostingResponse closePosting(@PathVariable Long id,
                                           @Valid @RequestBody(required = false) ClosePostingRequest request) {
        return jobs.close(id, request);
    }

    @PostMapping("/postings/{id}/reopen")
    @PreAuthorize("hasRole('ADMIN')")
    public JobPostingResponse reopenPosting(@PathVariable Long id) {
        return jobs.reopen(id);
    }
}
