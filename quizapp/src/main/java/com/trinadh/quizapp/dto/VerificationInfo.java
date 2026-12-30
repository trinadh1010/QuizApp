package com.trinadh.quizapp.dto;

import com.trinadh.quizapp.model.VerificationStatus;

import java.time.LocalDateTime;
import java.util.List;

public record VerificationInfo(Long id, VerificationStatus status, String applicantFullName,
                               String applicantDesignation, String verificationProvider, String providerResult,
                               LocalDateTime submittedAt, LocalDateTime reviewedAt, String reviewedBy,
                               String reviewNotes, List<DocumentInfo> documents) {
}
