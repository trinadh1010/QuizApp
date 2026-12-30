package com.trinadh.quizapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CourseRequest(
        @NotBlank(message = "Course name is required")
        @Size(max = 120, message = "Course name is too long")
        String name,

        @Size(max = 40, message = "Course code is too long")
        String code,

        @Size(max = 500, message = "Description is too long")
        String description,

        List<Long> teacherIds,
        List<Long> studentIds) {
}
