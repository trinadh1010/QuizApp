package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.MembershipDao;
import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.ChangePasswordRequest;
import com.trinadh.quizapp.dto.LoginResponse;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.AuthenticatedUser;
import com.trinadh.quizapp.security.CurrentUser;
import com.trinadh.quizapp.security.JwtService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class AuthService {

    @Autowired private UserDao userDao;
    @Autowired private MembershipDao membershipDao;
    @Autowired private OrganizationDao organizationDao;
    @Autowired private MembershipService membershipService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private RefreshTokenService refreshTokenService;
    @Autowired private AuditService auditService;

    public LoginResponse login(LoginRequest request) {

        String username = request.getUsername().trim();
        User user = userDao.findByUsername(username).orElse(null);

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            auditService.logAs(username, null, null, "LOGIN_FAILED", "User",
                    user != null ? user.getId() : null, "Wrong username or password");
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        assertCanSignIn(user);
        Organization workspace = membershipService.chooseWorkspace(user, null);
        remember(user, workspace);

        auditService.logAs(user.getUsername(), user.getRole().name(),
                workspace != null ? workspace.getId() : null, "LOGIN", "User", user.getId(), null);
        return buildResponse("Login successful", user, workspace, true);
    }

    /** Swaps a valid refresh token for a new access token and a new refresh token. */
    public LoginResponse refresh(String refreshToken) {
        RefreshTokenService.Consumed consumed = refreshTokenService.consume(refreshToken);
        User user = consumed.user();
        assertCanSignIn(user);
        Organization workspace = membershipService.chooseWorkspace(user, consumed.organizationId());
        return buildResponse("Token refreshed", user, workspace, true);
    }

    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenService.revoke(refreshToken);
        }
    }

    /** Current user, with fresh role / permission / workspace data (no new tokens). */
    @Transactional(readOnly = true)
    public LoginResponse me() {
        AuthenticatedUser current = CurrentUser.get();
        User user = userDao.findById(current.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));
        Organization workspace = current.getOrganizationId() == null ? null
                : organizationDao.findById(current.getOrganizationId()).orElse(null);
        return buildResponse("OK", user, workspace, false);
    }

    /** Makes another organization / group the active one. Returns new tokens for it. */
    @Transactional
    public LoginResponse switchWorkspace(Long organizationId, String oldRefreshToken) {
        AuthenticatedUser current = CurrentUser.get();
        User user = userDao.findById(current.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));
        if (user.getRole() == Role.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The platform administrator has no workspaces");
        }
        Organization target = null;
        for (Organization o : membershipService.usableOrganizations(user.getId())) {
            if (o.getId().equals(organizationId)) {
                target = o;
            }
        }
        if (target == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "You are not a member of this organization or group");
        }
        remember(user, target);
        if (oldRefreshToken != null && !oldRefreshToken.isBlank()) {
            refreshTokenService.revoke(oldRefreshToken);
        }
        auditService.logAs(user.getUsername(), user.getRole().name(), target.getId(), "WORKSPACE_SWITCHED",
                "Organization", target.getId(), target.getName());
        return buildResponse("Switched to " + target.getName(), user, target, true);
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = userDao.findById(CurrentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userDao.save(user);
        // Other devices must log in again
        refreshTokenService.revokeAllForUser(user.getId());
        auditService.log("PASSWORD_CHANGED", "User", user.getId(), null);
    }

    private void remember(User user, Organization workspace) {
        Long id = workspace == null ? null : workspace.getId();
        if (id != null && !id.equals(user.getLastOrganizationId())) {
            user.setLastOrganizationId(id);
            userDao.save(user);
        }
    }

    /**
     * Explains clearly why a user cannot sign in. Owners (ADMIN, TUTOR) need a usable organization or group;
     * teachers and students only need an active account (they may have no workspace yet).
     */
    private void assertCanSignIn(User user) {
        if (user.getRole() == Role.ADMIN) {
            Organization organization = membershipService.firstOrganizationOf(user.getId());
            if (organization == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is not linked to an organization");
            }
            switch (organization.getStatus()) {
                case PENDING:
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Your organization registration is still waiting for approval by the platform administrator.");
                case REJECTED:
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Your organization registration was rejected."
                                    + reasonSuffix(organization.getStatusReason()));
                case SUSPENDED:
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Your organization has been suspended." + reasonSuffix(organization.getStatusReason()));
                case DEACTIVATED:
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Your organization has been deactivated." + reasonSuffix(organization.getStatusReason()));
                default:
                    break;
            }
        } else if (user.getRole() == Role.TUTOR) {
            if (membershipService.usableOrganizations(user.getId()).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "None of your groups is active. Please contact the platform administrator.");
            }
        }
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account has been deactivated. Please contact your administrator.");
        }
    }

    private String reasonSuffix(String reason) {
        return reason == null || reason.isBlank() ? "" : " Reason: " + reason;
    }

    private LoginResponse buildResponse(String message, User user, Organization workspace, boolean withTokens) {
        Long organizationId = workspace != null ? workspace.getId() : null;

        List<String> permissions = new ArrayList<>();
        if (workspace != null) {
            if (user.getRole() == Role.ADMIN || user.getRole() == Role.TUTOR) {
                for (Permission permission : Permission.values()) {
                    permissions.add(permission.name());
                }
            } else if (user.getRole() == Role.TEACHER) {
                membershipDao.findByUserIdAndOrganizationId(user.getId(), workspace.getId())
                        .ifPresent(m -> m.getPermissions().forEach(p -> permissions.add(p.name())));
            }
        }

        return LoginResponse.builder()
                .message(message)
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole())
                .token(withTokens ? jwtService.generateAccessToken(user, organizationId) : null)
                .refreshToken(withTokens ? refreshTokenService.issue(user, organizationId) : null)
                .organizationId(organizationId)
                .organizationName(workspace != null ? workspace.getName() : null)
                .organizationCode(workspace != null ? workspace.getOrgCode() : null)
                .organizationKind(workspace != null ? workspace.getKind().name() : null)
                .workspaces(membershipService.workspaces(user))
                .permissions(permissions)
                .build();
    }
}
