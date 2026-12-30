package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationType;

import java.time.LocalDate;

/** A posting as a teacher looking for a job sees it. */
public record PublicJobResponse(Long id, String title, String subject, String description, Integer openings,
                                LocalDate deadline, Long organizationId, String organizationName,
                                OrganizationType organizationType, String address, boolean applied) {
}
