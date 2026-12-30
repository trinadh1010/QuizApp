package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.*;
import com.trinadh.quizapp.dto.*;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Operations of an organization administrator (the principal). Everything is limited to the
 * administrator's own organization: every lookup uses CurrentUser.organizationId().
 */
@Service
public class AdminService {

    /** Permissions a new teacher gets when the administrator does not choose any. */
    public static final Set<Permission> DEFAULT_TEACHER_PERMISSIONS = MembershipService.DEFAULT_TEACHER_PERMISSIONS;

    @Autowired private UserDao userDao;
    @Autowired private MembershipDao membershipDao;
    @Autowired private MembershipService membershipService;
    @Autowired private NotificationService notificationService;
    @Autowired private OrganizationDao organizationDao;
    @Autowired private CourseDao courseDao;
    @Autowired private Quizdao quizdao;
    @Autowired private Questiondao questiondao;
    @Autowired private QuizAttemptDao quizAttemptDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RefreshTokenService refreshTokenService;
    @Autowired private AuditService auditService;

    // ---------- organization profile ----------

    @Transactional(readOnly = true)
    public OrganizationResponse getOrganization() {
        return SuperAdminService.toResponse(currentOrganization());
    }

    @Transactional
    public OrganizationResponse updateOrganization(OrganizationProfileRequest request) {
        Organization organization = currentOrganization();
        if (organization.getKind() == OrganizationKind.GROUP) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use the group settings to change a group");
        }
        String email = request.officialEmail().trim();

        if (organizationDao.existsByOfficialEmailIgnoreCaseAndIdNot(email, organization.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another organization already uses this email");
        }

        organization.setName(request.name().trim());
        organization.setType(request.type());
        organization.setOfficialEmail(email);
        organization.setContactNumber(request.contactNumber().trim());
        organization.setAddress(request.address().trim());
        organizationDao.save(organization);

        auditService.log("ORGANIZATION_PROFILE_UPDATED", "Organization", organization.getId(), organization.getName());
        return SuperAdminService.toResponse(organization);
    }

    // ---------- teachers and students ----------

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role role) {
        Long organizationId = CurrentUser.organizationId();
        List<User> users;
        if (role == null) {
            users = userDao.findByOrganizationIdAndRoleIn(organizationId, List.of(Role.TEACHER, Role.STUDENT));
        } else if (role == Role.TEACHER || role == Role.STUDENT) {
            users = userDao.findByOrganizationIdAndRole(organizationId, role);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be TEACHER or STUDENT");
        }

        Map<Long, Membership> memberships = new HashMap<>();
        for (Membership m : membershipDao.findByOrganizationId(organizationId)) {
            memberships.put(m.getUserId(), m);
        }

        List<UserResponse> result = new ArrayList<>();
        users.stream()
                .sorted(Comparator.comparing(u -> displayName(u).toLowerCase()))
                .forEach(u -> result.add(toResponse(u, memberships.get(u.getId()))));
        return result;
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        if (request.role() != Role.TEACHER && request.role() != Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can only create TEACHER and STUDENT accounts");
        }
        Organization organization = currentOrganization();
        if (organization.getKind() == OrganizationKind.GROUP && request.role() == Role.TEACHER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A private group has only students. You are its teacher.");
        }
        String username = request.username().trim();
        if (userDao.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This username is already taken. If the person already has an account, ask them to send a join request instead.");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setFullName(request.fullName().trim());
        user.setEmail(blankToNull(request.email()));
        user.setActive(true);
        user.setCreatedByOrganizationId(organization.getId());
        user.setLastOrganizationId(organization.getId());
        userDao.save(user);

        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        if (request.role() == Role.TEACHER) {
            permissions.addAll(request.permissions() == null || request.permissions().isEmpty()
                    ? DEFAULT_TEACHER_PERMISSIONS : request.permissions());
        }
        Membership membership = membershipService.add(user.getId(), organization.getId(), permissions);

        auditService.log("USER_CREATED", "User", user.getId(), request.role() + " " + username);
        return toResponse(user, membership);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = findManagedUser(id);
        Membership membership = findMembership(user);
        boolean createdHere = CurrentUser.organizationId().equals(user.getCreatedByOrganizationId());

        // Name, e-mail and password belong to the person. Only the owner who created the account may change them.
        if (createdHere) {
            user.setFullName(request.fullName().trim());
            user.setEmail(blankToNull(request.email()));
            if (request.password() != null && !request.password().isBlank()) {
                user.setPassword(passwordEncoder.encode(request.password()));
                refreshTokenService.revokeAllForUser(user.getId());
            }
        } else if (request.password() != null && !request.password().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This person registered by themselves. Only they can change their password.");
        }
        if (user.getRole() == Role.TEACHER && request.permissions() != null) {
            Set<Permission> permissions = EnumSet.noneOf(Permission.class);
            permissions.addAll(request.permissions());
            membership.setPermissions(permissions);
            membershipDao.save(membership);
        }
        userDao.save(user);

        auditService.log("USER_UPDATED", "User", user.getId(), user.getUsername());
        return toResponse(user, membership);
    }

    /** Activates or deactivates the person in THIS organization only. */
    @Transactional
    public UserResponse setUserActive(Long id, boolean active) {
        User user = findManagedUser(id);
        if (user.getId().equals(CurrentUser.get().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot change your own status");
        }
        Membership membership = findMembership(user);
        membership.setActive(active);
        membershipDao.save(membership);

        auditService.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "User", user.getId(), user.getUsername());
        return toResponse(user, membership);
    }

    /** Takes a teacher or student out of the organization. Their account and other memberships stay. */
    @Transactional
    public void removeMember(Long id) {
        User user = findManagedUser(id);
        Organization organization = currentOrganization();
        membershipService.remove(user.getId(), organization.getId());

        notificationService.notify(user.getId(), "REMOVED",
                "You were removed from " + organization.getName(),
                "You are no longer a member of " + organization.getName() + ".", "/");
        auditService.log("MEMBER_REMOVED", "User", user.getId(), user.getRole() + " " + user.getUsername());
    }

    // ---------- dashboard numbers and audit log ----------

    @Transactional(readOnly = true)
    public OrgStats stats() {
        Long id = CurrentUser.organizationId();
        return new OrgStats(
                userDao.countByOrganizationIdAndRole(id, Role.TEACHER),
                userDao.countByOrganizationIdAndRole(id, Role.STUDENT),
                courseDao.countByOrganizationId(id),
                quizdao.countByOrganizationId(id),
                questiondao.countByOrganizationId(id),
                quizAttemptDao.countByOrganizationId(id));
    }

    public List<AuditLog> auditLogs() {
        return auditService.organizationLogs(CurrentUser.organizationId());
    }

    // ---------- helpers ----------

    private Organization currentOrganization() {
        return organizationDao.findById(CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    /** A teacher or student of the owner's own organization. Anything else is "not found". */
    private User findManagedUser(Long id) {
        User user = userDao.findByIdAndOrganizationId(id, CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() != Role.TEACHER && user.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return user;
    }

    private Membership findMembership(User user) {
        return membershipDao.findByUserIdAndOrganizationId(user.getId(), CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String displayName(User user) {
        return user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getUsername();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static UserResponse toResponse(User u, Membership m) {
        List<String> permissions = new ArrayList<>();
        if (u.getRole() == Role.TEACHER && m != null) {
            m.getPermissions().stream().map(Permission::name).sorted().forEach(permissions::add);
        }
        boolean active = u.isActive() && (m == null || m.isActive());
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.getRole(),
                active, permissions, u.getCreatedAt());
    }
}
