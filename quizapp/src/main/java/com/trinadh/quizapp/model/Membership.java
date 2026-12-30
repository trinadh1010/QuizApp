package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * "This user belongs to this organization (or group)". One person can have several memberships.
 * Their ROLE is a property of the account (User.role); the membership holds only what is specific
 * to one organization: whether it is active there and, for teachers, the permissions granted there.
 */
@Entity
@Table(name = "memberships",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "organization_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    /** False = deactivated in this organization only (the account itself still works elsewhere). */
    private boolean active = true;

    /** Permissions granted by the owner (teachers only). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "membership_permissions", joinColumns = @JoinColumn(name = "membership_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission")
    private Set<Permission> permissions = new HashSet<>();

    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
