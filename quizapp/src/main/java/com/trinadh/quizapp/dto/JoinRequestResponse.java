package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.JoinRequestStatus;
import com.trinadh.quizapp.model.OrganizationKind;
import com.trinadh.quizapp.model.Role;

import java.time.LocalDateTime;

public record JoinRequestResponse(Long id, Long organizationId, String organizationName, OrganizationKind kind,
                                  Long userId, String username, String fullName, String email, Role role,
                                  Long jobPostingId, String jobTitle, String message, JoinRequestStatus status,
                                  String decisionReason, LocalDateTime createdAt, LocalDateTime decidedAt,
                                  long documentCount) {
}
