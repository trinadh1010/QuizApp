package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record JobPostingRequest(
        @NotBlank(message = "Title is required") @Size(max = 150, message = "Title is too long") String title,
        @Size(max = 100, message = "Subject is too long") String subject,
        @Size(max = 2000, message = "Description is too long") String description,
        @Min(value = 1, message = "At least one opening") @Max(value = 1000, message = "Too many openings") Integer openings,
        LocalDate deadline) {
}
