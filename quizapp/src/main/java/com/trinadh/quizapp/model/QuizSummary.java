package com.trinadh.quizapp.model;

/** Lightweight quiz info for the quiz list (never includes answers). */
public record QuizSummary(Integer id, String title, int questionCount, Long courseId, String courseName,
                          boolean active, String createdBy, long attemptCount) {
}
