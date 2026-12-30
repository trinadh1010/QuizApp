package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Record of an important action (logins, approvals, account changes...). */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime createdAt;
    private String actorUsername;
    private String actorRole;
    private Long organizationId;
    private String action;
    private String targetType;
    private String targetId;

    @Column(length = 500)
    private String details;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
