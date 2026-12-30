package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.Role;

import java.time.LocalDateTime;
import java.util.List;

public record UserResponse(Long id, String username, String fullName, String email, Role role,
                           boolean active, List<String> permissions, LocalDateTime createdAt) {
}
