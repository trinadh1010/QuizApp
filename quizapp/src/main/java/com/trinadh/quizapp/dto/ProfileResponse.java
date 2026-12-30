package com.trinadh.quizapp.dto;

import java.util.List;

public record ProfileResponse(Long userId, String fullName, String email, String qualification,
                              Integer experienceYears, String subjects, String bio, String phone,
                              List<TeacherDocumentInfo> documents) {
}
