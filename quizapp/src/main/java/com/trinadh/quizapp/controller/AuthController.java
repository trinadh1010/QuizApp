package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.dto.ChangePasswordRequest;
import com.trinadh.quizapp.dto.LoginResponse;
import com.trinadh.quizapp.dto.OrganizationRegistrationRequest;
import com.trinadh.quizapp.dto.RefreshRequest;
import com.trinadh.quizapp.dto.SimpleRegistrationRequest;
import com.trinadh.quizapp.dto.SwitchWorkspaceRequest;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.service.SelfRegistrationService;
import com.trinadh.quizapp.model.LoginRequest;
import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.service.AuthService;
import com.trinadh.quizapp.service.OrganizationRegistrationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/Auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private OrganizationRegistrationService registrationService;

    @Autowired
    private SelfRegistrationService selfRegistrationService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** Swaps a refresh token for a new access token (and a new refresh token). */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestBody(required = false) RefreshRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    @GetMapping("/me")
    public ResponseEntity<LoginResponse> me() {
        return ResponseEntity.ok(authService.me());
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ResponseEntity.ok(Map.of("message", "Password changed. Please log in again on your other devices."));
    }

    /** Public: an organization asks to join the platform. The request waits for Super Administrator approval. */
    @PostMapping(value = "/register-organization", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> registerOrganization(
            @Valid @ModelAttribute OrganizationRegistrationRequest request) {
        Organization organization = registrationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Your registration was submitted and is waiting for review. "
                        + "You can log in after the platform administrator approves it.",
                "status", organization.getStatus().name()));
    }

    /** Switches the active organization / group. Returns new tokens for it. */
    @PostMapping("/switch-workspace")
    public ResponseEntity<LoginResponse> switchWorkspace(@Valid @RequestBody SwitchWorkspaceRequest request) {
        return ResponseEntity.ok(authService.switchWorkspace(request.organizationId(), request.refreshToken()));
    }

    /** Public: a teacher creates an account. Teachers can only join existing organizations, never create one. */
    @PostMapping("/register-teacher")
    public ResponseEntity<Map<String, String>> registerTeacher(@Valid @RequestBody SimpleRegistrationRequest request) {
        selfRegistrationService.register(Role.TEACHER, request);
        return created("Your teacher account is ready. Log in, add your qualifications and send a request to an organization.");
    }

    /** Public: a student creates an account. */
    @PostMapping("/register-student")
    public ResponseEntity<Map<String, String>> registerStudent(@Valid @RequestBody SimpleRegistrationRequest request) {
        selfRegistrationService.register(Role.STUDENT, request);
        return created("Your student account is ready. Log in and join an organization or group with its code.");
    }

    /** Public: a private tutor creates an account together with a first learning group. */
    @PostMapping("/register-tutor")
    public ResponseEntity<Map<String, String>> registerTutor(@Valid @RequestBody SimpleRegistrationRequest request) {
        selfRegistrationService.register(Role.TUTOR, request);
        return created("Your tutor account and your first group are ready. Log in to get the invite code for your students.");
    }

    private ResponseEntity<Map<String, String>> created(String message) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", message));
    }
}
