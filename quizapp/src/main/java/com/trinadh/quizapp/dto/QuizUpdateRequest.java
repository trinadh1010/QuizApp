package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuizUpdateRequest(
        @NotBlank(message = "Quiz title is required")
        @Size(max = 150, message = "Quiz title is too long")
        String title,
        Long courseId,
        Boolean active) {
}
