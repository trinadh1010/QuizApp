package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.AuditLog;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Organization / group owner area. Only an owner (ADMIN or TUTOR) may call this, and only for their own workspace. */
@RestController
@RequestMapping("/Admin")
@PreAuthorize("hasAnyRole('ADMIN','TUTOR')")
public class AdminController {

    @Autowired
    private AdminService service;

    @GetMapping("/stats")
    public OrgStats stats() {
        return service.stats();
    }

    @GetMapping("/organization")
    public OrganizationResponse organization() {
        return service.getOrganization();
    }

    @PutMapping("/organization")
    public OrganizationResponse updateOrganization(@Valid @RequestBody OrganizationProfileRequest request) {
        return service.updateOrganization(request);
    }

    /** role = TEACHER or STUDENT (optional filter). */
    @GetMapping("/users")
    public List<UserResponse> users(@RequestParam(required = false) Role role) {
        return service.listUsers(role);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody UserCreateRequest request) {
        return service.createUser(request);
    }

    @PutMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return service.updateUser(id, request);
    }

    @PatchMapping("/users/{id}/status")
    public UserResponse userStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return service.setUserActive(id, request.active());
    }

    /** Takes a teacher or student out of the organization (their account stays). */
    @DeleteMapping("/users/{id}")
    public java.util.Map<String, String> removeMember(@PathVariable Long id) {
        service.removeMember(id);
        return java.util.Map.of("message", "Member removed");
    }

    @GetMapping("/audit-logs")
    public List<AuditLog> auditLogs() {
        return service.auditLogs();
    }
}
