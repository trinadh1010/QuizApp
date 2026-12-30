package com.trinadh.quizapp.dto;

import java.time.LocalDateTime;

public record GroupResponse(Long id, String name, String code, boolean autoApprove, long studentCount,
                            LocalDateTime createdAt) {
}
