package com.trinadh.quizapp.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

/** Access to the logged-in user. Services use organizationId() to keep every query inside one organization. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue");
    }

    /** The active workspace of the logged-in user. Without one (Super Admin, or nothing joined yet) the answer is 403. */
    public static Long organizationId() {
        Long id = get().getOrganizationId();
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not working in any organization or group right now. Join one first.");
        }
        return id;
    }
}
