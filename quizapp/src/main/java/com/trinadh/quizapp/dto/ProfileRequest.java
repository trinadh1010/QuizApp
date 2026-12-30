package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 200, message = "Qualification is too long") String qualification,
        @Min(value = 0, message = "Experience cannot be negative")
        @Max(value = 60, message = "Experience is not realistic") Integer experienceYears,
        @Size(max = 200, message = "Subjects text is too long") String subjects,
        @Size(max = 1000, message = "About text is too long") String bio,
        @Pattern(regexp = "^$|^[0-9+()\\-\\s]{7,20}$", message = "Phone number is not valid") String phone) {
}
