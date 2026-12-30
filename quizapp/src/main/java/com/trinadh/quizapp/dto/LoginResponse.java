package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.Role;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** Returned by login, refresh and /Auth/me. `token` is the short-lived access token. */
@Getter
@Builder
public class LoginResponse {
    private final String message;
    private final Long userId;
    private final String username;
    private final String fullName;
    private final Role role;
    private final String token;
    private final String refreshToken;
    private final Long organizationId;
    private final String organizationName;
    private final String organizationCode;
    /** INSTITUTION or GROUP (null when the user has no active workspace). */
    private final String organizationKind;
    /** Every organization / group this user can switch to. */
    private final List<WorkspaceInfo> workspaces;
    private final List<String> permissions;
}
