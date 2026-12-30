package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A certificate, degree or other proof uploaded by a teacher. Stored in the private upload folder. */
@Entity
@Table(name = "teacher_documents")
@Getter
@Setter
@NoArgsConstructor
public class TeacherDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TeacherDocumentType documentType;

    private String title;
    private String originalFileName;

    @Column(nullable = false)
    private String storedFileName;

    private String contentType;
    private long sizeBytes;
    private LocalDateTime uploadedAt;

    @PrePersist
    void onCreate() {
        uploadedAt = LocalDateTime.now();
    }
}
