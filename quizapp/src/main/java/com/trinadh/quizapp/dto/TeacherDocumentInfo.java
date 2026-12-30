package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.TeacherDocumentType;

import java.time.LocalDateTime;

public record TeacherDocumentInfo(Long id, TeacherDocumentType type, String title, String fileName,
                                  String contentType, long sizeBytes, LocalDateTime uploadedAt) {
}
