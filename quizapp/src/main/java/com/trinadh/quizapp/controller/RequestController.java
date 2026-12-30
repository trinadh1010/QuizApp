package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.JoinRequestCreate;
import com.trinadh.quizapp.dto.JoinRequestResponse;
import com.trinadh.quizapp.dto.PublicJobResponse;
import com.trinadh.quizapp.service.JobService;
import com.trinadh.quizapp.service.JoinRequestService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Teachers and students: join requests, job applications and the job board. */
@RestController
@PreAuthorize("hasAnyRole('TEACHER','STUDENT')")
public class RequestController {

    @Autowired private JoinRequestService requests;
    @Autowired private JobService jobs;

    @PostMapping("/Requests")
    @ResponseStatus(HttpStatus.CREATED)
    public JoinRequestResponse create(@Valid @RequestBody JoinRequestCreate request) {
        return requests.create(request);
    }

    @GetMapping("/Requests/mine")
    public List<JoinRequestResponse> mine() {
        return requests.mine();
    }

    @DeleteMapping("/Requests/{id}")
    public Map<String, String> withdraw(@PathVariable Long id) {
        requests.withdraw(id);
        return Map.of("message", "Request withdrawn");
    }

    /** Teachers only: organizations that are recruiting. */
    @GetMapping("/Jobs")
    @PreAuthorize("hasRole('TEACHER')")
    public List<PublicJobResponse> jobs(@RequestParam(required = false) String search) {
        return jobs.openJobs(search);
    }
}
