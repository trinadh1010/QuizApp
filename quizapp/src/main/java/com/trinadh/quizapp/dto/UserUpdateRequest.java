package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.Permission;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UserUpdateRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name is too long")
        String fullName,

        @Email(message = "Email is not valid")
        @Size(max = 150, message = "Email is too long")
        String email,

        /** Optional: set a new password for the user. */
        @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{8,100}$",
                message = "Password must be 8 to 100 characters and contain letters and numbers")
        String password,

        /** Only used for teachers. Null = keep the current permissions. */
        Set<Permission> permissions) {
}
