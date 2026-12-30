package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The registration request of an organization and the Super Administrator's review of it. */
@Entity
@Table(name = "organization_verifications")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationStatus status = VerificationStatus.PENDING;

    private String applicantFullName;
    private String applicantDesignation;

    /** Name of the verification provider that processed the request (see OrganizationVerificationProvider). */
    private String verificationProvider;

    @Column(length = 500)
    private String providerResult;

    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private String reviewedBy;

    @Column(length = 1000)
    private String reviewNotes;

    @OneToMany(mappedBy = "verification", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VerificationDocument> documents = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}
