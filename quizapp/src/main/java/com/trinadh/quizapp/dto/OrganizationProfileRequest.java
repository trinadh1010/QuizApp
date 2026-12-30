package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrganizationProfileRequest(
        @NotBlank(message = "Organization name is required")
        @Size(max = 150, message = "Organization name is too long")
        String name,

        @NotNull(message = "Organization type is required")
        OrganizationType type,

        @NotBlank(message = "Official email is required")
        @Email(message = "Official email is not valid")
        String officialEmail,

        @NotBlank(message = "Contact number is required")
        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Contact number is not valid")
        String contactNumber,

        @NotBlank(message = "Address is required")
        @Size(max = 500, message = "Address is too long")
        String address) {
}
