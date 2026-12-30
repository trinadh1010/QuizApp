package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.Permission;
import com.trinadh.quizapp.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** Used by an organization administrator to create a teacher or a student. */
public record UserCreateRequest(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[A-Za-z0-9._-]{3,50}$",
                message = "Username must be 3 to 50 characters: letters, numbers, dot, underscore or hyphen")
        String username,

        @NotBlank(message = "Password is required")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,100}$",
                message = "Password must be 8 to 100 characters and contain letters and numbers")
        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name is too long")
        String fullName,

        @Email(message = "Email is not valid")
        @Size(max = 150, message = "Email is too long")
        String email,

        @NotNull(message = "Role is required")
        Role role,

        /** Only used for teachers. When empty, a default set is granted. */
        Set<Permission> permissions) {
}
