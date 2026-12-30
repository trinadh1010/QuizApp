package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.JobPostingStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A posting as the owner sees it. */
public record JobPostingResponse(Long id, String title, String subject, String description, Integer openings,
                                 LocalDate deadline, JobPostingStatus status, LocalDateTime createdAt,
                                 long pendingApplications, long totalApplications) {
}
