package com.trinadh.quizapp.security;

import com.trinadh.quizapp.model.Permission;
import com.trinadh.quizapp.model.Role;

import java.util.Set;

/** The logged-in user, available to services through CurrentUser.get(). */
public class AuthenticatedUser {

    private final Long id;
    private final String username;
    private final Role role;
    private final Long organizationId;
    private final Set<Permission> permissions;

    public AuthenticatedUser(Long id, String username, Role role, Long organizationId, Set<Permission> permissions) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.organizationId = organizationId;
        this.permissions = permissions;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    /** The workspace the user is working in. Null for the SUPER_ADMIN and for teachers / students who joined nothing yet. */
    public Long getOrganizationId() {
        return organizationId;
    }

    /** True for an organization owner (ADMIN) and for a private tutor (TUTOR): both run their own workspace. */
    public boolean isAdmin() {
        return role == Role.ADMIN || role == Role.TUTOR;
    }

    public boolean isOwner() {
        return isAdmin();
    }

    public boolean isTeacher() {
        return role == Role.TEACHER;
    }

    public boolean isStudent() {
        return role == Role.STUDENT;
    }

    /** An organization ADMIN has every permission; a teacher only the granted ones. */
    public boolean hasPermission(Permission permission) {
        return isAdmin() || (role == Role.TEACHER && permissions.contains(permission));
    }

    @Override
    public String toString() {
        return username;
    }
}
