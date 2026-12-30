package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationKind;
import com.trinadh.quizapp.model.OrganizationStatus;
import com.trinadh.quizapp.model.OrganizationType;

import java.time.LocalDateTime;

/** One row in the Super Administrator's organization list. */
public record OrganizationSummary(Long id, String orgCode, String name, OrganizationType type,
                                  OrganizationStatus status, String officialEmail, LocalDateTime createdAt,
                                  String adminName, String adminUsername, long teacherCount, long studentCount,
                                  OrganizationKind kind) {
}
