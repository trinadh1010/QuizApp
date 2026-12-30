package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A teacher or student asking to join an organization or group (optionally as an answer to a job posting). */
@Entity
@Table(name = "join_requests")
@Getter
@Setter
@NoArgsConstructor
public class JoinRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long organizationId;

    @Column(nullable = false)
    private Long userId;

    /** TEACHER or STUDENT, the role of the applicant when the request was sent. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role requesterRole;

    /** Set when the teacher applied to a published job posting. */
    private Long jobPostingId;

    @Column(length = 600)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JoinRequestStatus status = JoinRequestStatus.PENDING;

    @Column(length = 1000)
    private String decisionReason;

    private String decidedBy;
    private LocalDateTime createdAt;
    private LocalDateTime decidedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
