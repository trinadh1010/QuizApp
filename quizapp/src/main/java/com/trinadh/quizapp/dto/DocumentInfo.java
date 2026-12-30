package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.DocumentType;

import java.time.LocalDateTime;

public record DocumentInfo(Long id, DocumentType documentType, String fileName, String contentType,
                           Long sizeBytes, LocalDateTime uploadedAt) {
}
