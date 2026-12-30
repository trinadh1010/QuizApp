package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationKind;

/** One organization or group the user can work in. */
public record WorkspaceInfo(Long organizationId, String name, String code, OrganizationKind kind) {
}
