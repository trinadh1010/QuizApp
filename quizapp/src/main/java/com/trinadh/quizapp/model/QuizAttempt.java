package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One submitted quiz result for one student (powers the result history). */
@Entity
@Data
@NoArgsConstructor
public class QuizAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long organizationId;
    private Long courseId;
    private String username;
    private String studentName;
    private Integer quizId;
    private String quizTitle;
    private Integer score;
    private Integer totalQuestions;
    private LocalDateTime attemptedAt;

    @PrePersist
    void onCreate() {
        attemptedAt = LocalDateTime.now();
    }
}
