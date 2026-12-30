package com.trinadh.quizapp.dto;

import java.util.Map;

public record PlatformStats(Map<String, Long> organizationsByStatus, long totalOrganizations, long admins,
                            long teachers, long students, long quizzes, long questions, long attempts) {
}
