package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationKind;
import com.trinadh.quizapp.model.OrganizationStatus;
import com.trinadh.quizapp.model.OrganizationType;

import java.time.LocalDateTime;

public record OrganizationResponse(Long id, String orgCode, String name, OrganizationType type,
                                   OrganizationStatus status, String officialEmail, String contactNumber,
                                   String address, String statusReason, LocalDateTime createdAt,
                                   OrganizationKind kind, boolean recruiting, boolean autoApprove) {
}
