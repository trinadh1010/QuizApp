package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.NotNull;

public record SwitchWorkspaceRequest(@NotNull(message = "Choose a workspace") Long organizationId,
                                     String refreshToken) {
}
