package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GroupRequest(
        @NotBlank(message = "Group name is required")
        @Size(max = 150, message = "Group name is too long")
        String name,
        /** true = students join at once with the code; false = the tutor approves each student. */
        Boolean autoApprove) {
}
