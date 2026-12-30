package com.trinadh.quizapp.dto;

import java.util.List;

public record CourseResponse(Long id, String name, String code, String description,
                             List<UserSummary> teachers, List<UserSummary> students) {
}
