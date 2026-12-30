package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A college, school, company or institute. All other data belongs to exactly one organization. */
@Entity
@Table(name = "organizations")
@Getter
@Setter
@NoArgsConstructor
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique public Organization ID, generated when the Super Administrator approves the request. */
    @Column(unique = true)
    private String orgCode;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrganizationType type;

    @Column(nullable = false)
    private String officialEmail;

    private String contactNumber;

    @Column(length = 500)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrganizationStatus status = OrganizationStatus.PENDING;

    /** Reason given for the last reject / suspend / deactivate decision. */
    @Column(length = 1000)
    private String statusReason;

    private LocalDateTime createdAt;
    private LocalDateTime statusChangedAt;

    /** INSTITUTION (official, verified) or GROUP (a private tutor's learning group). Null = INSTITUTION (old rows). */
    @Enumerated(EnumType.STRING)
    private OrganizationKind kind;

    /** Institutions only: is the organization looking for teachers? Wrapper type: old rows are null. */
    private Boolean recruiting;

    /** Groups only: students join immediately (true) or wait for the tutor's approval (false). */
    private Boolean autoApprove;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public OrganizationKind getKind() {
        return kind == null ? OrganizationKind.INSTITUTION : kind;
    }

    public boolean isRecruiting() {
        return recruiting != null && recruiting;
    }

    public void setRecruiting(boolean recruiting) {
        this.recruiting = recruiting;
    }

    public boolean isAutoApprove() {
        return autoApprove == null || autoApprove;
    }

    public void setAutoApprove(boolean autoApprove) {
        this.autoApprove = autoApprove;
    }
}
