package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.NotNull;

public record RecruitmentRequest(@NotNull(message = "enabled is required") Boolean enabled) {
}
