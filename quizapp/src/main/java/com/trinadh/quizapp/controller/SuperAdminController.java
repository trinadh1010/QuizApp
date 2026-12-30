package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.AuditLog;
import com.trinadh.quizapp.model.OrganizationKind;
import com.trinadh.quizapp.model.OrganizationStatus;
import com.trinadh.quizapp.service.SuperAdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Platform management. Only the SUPER_ADMIN may call anything in here. */
@RestController
@RequestMapping("/SuperAdmin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {

    @Autowired
    private SuperAdminService service;

    @GetMapping("/stats")
    public PlatformStats stats() {
        return service.stats();
    }

    @GetMapping("/organizations")
    public List<OrganizationSummary> organizations(@RequestParam(required = false) OrganizationStatus status,
                                                    @RequestParam(required = false) OrganizationKind kind) {
        return service.listOrganizations(status, kind);
    }

    @GetMapping("/organizations/{id}")
    public OrganizationDetail organization(@PathVariable Long id) {
        return service.getOrganization(id);
    }

    @PostMapping("/organizations/{id}/approve")
    public OrganizationResponse approve(@PathVariable Long id, @Valid @RequestBody(required = false) ReasonRequest body) {
        return service.approve(id, body == null ? null : body.reason());
    }

    @PostMapping("/organizations/{id}/reject")
    public OrganizationResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) ReasonRequest body) {
        return service.reject(id, body == null ? null : body.reason());
    }

    @PostMapping("/organizations/{id}/suspend")
    public OrganizationResponse suspend(@PathVariable Long id, @Valid @RequestBody(required = false) ReasonRequest body) {
        return service.changeStatus(id, "suspend", body == null ? null : body.reason());
    }

    @PostMapping("/organizations/{id}/deactivate")
    public OrganizationResponse deactivate(@PathVariable Long id, @Valid @RequestBody(required = false) ReasonRequest body) {
        return service.changeStatus(id, "deactivate", body == null ? null : body.reason());
    }

    @PostMapping("/organizations/{id}/activate")
    public OrganizationResponse activate(@PathVariable Long id) {
        return service.changeStatus(id, "activate", null);
    }

    /** Downloads one verification document. It is always sent as an attachment, never displayed by the browser. */
    @GetMapping("/organizations/{id}/documents/{documentId}")
    public ResponseEntity<Resource> document(@PathVariable Long id, @PathVariable Long documentId) {
        String[] metadata = new String[2];
        Resource resource = service.loadDocument(id, documentId, metadata);

        MediaType type = MediaType.APPLICATION_OCTET_STREAM;
        if (metadata[0] != null) {
            try {
                type = MediaType.parseMediaType(metadata[0]);
            } catch (RuntimeException ignored) {
                // keep octet-stream
            }
        }
        String fileName = metadata[1] != null ? metadata[1] : "document";

        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }

    @GetMapping("/admins")
    public List<AdminUserResponse> admins() {
        return service.listAdmins();
    }

    @PatchMapping("/admins/{userId}/status")
    public AdminUserResponse adminStatus(@PathVariable Long userId, @Valid @RequestBody StatusRequest body) {
        return service.setAdminActive(userId, body.active());
    }

    @PostMapping("/admins/{userId}/reset-password")
    public Map<String, String> resetPassword(@PathVariable Long userId, @Valid @RequestBody ResetPasswordRequest body) {
        service.resetAdminPassword(userId, body.newPassword());
        return Map.of("message", "Password reset. The administrator must log in again.");
    }

    @GetMapping("/audit-logs")
    public List<AuditLog> auditLogs() {
        return service.auditLogs();
    }
}
