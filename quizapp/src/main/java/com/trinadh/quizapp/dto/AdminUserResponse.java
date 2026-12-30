package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationStatus;

/** An organization administrator, as seen by the Super Administrator. */
public record AdminUserResponse(Long id, String username, String fullName, String email, boolean active,
                                Long organizationId, String organizationName, OrganizationStatus organizationStatus) {
}
