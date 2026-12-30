package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.MembershipDao;
import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.GroupRequest;
import com.trinadh.quizapp.dto.GroupResponse;
import com.trinadh.quizapp.model.*;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Private learning groups. A group is a light-weight workspace owned by a private tutor (role TUTOR):
 * no verification, students join with the invite code, the group is NOT listed anywhere.
 */
@Service
public class GroupService {

    static final int MAX_GROUPS_PER_TUTOR = 5;
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired private OrganizationDao organizationDao;
    @Autowired private MembershipDao membershipDao;
    @Autowired private UserDao userDao;
    @Autowired private MembershipService membershipService;
    @Autowired private AuditService auditService;

    /** Creates a group and makes the user its owner. Used by tutor registration and by "create another group". */
    @Transactional
    public Organization createGroup(User tutor, String name, boolean autoApprove) {
        Organization group = new Organization();
        group.setKind(OrganizationKind.GROUP);
        group.setName(name.trim());
        group.setType(OrganizationType.OTHER);
        group.setOfficialEmail("group@groups.invalid");
        group.setStatus(OrganizationStatus.ACTIVE);
        group.setStatusChangedAt(LocalDateTime.now());
        group.setAutoApprove(autoApprove);
        group.setOrgCode(newCode());
        group = organizationDao.save(group);
        membershipService.add(tutor.getId(), group.getId(), null);
        return group;
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> myGroups() {
        List<GroupResponse> result = new ArrayList<>();
        Long userId = CurrentUser.get().getId();
        for (Membership m : membershipDao.findByUserIdOrderByIdAsc(userId)) {
            organizationDao.findById(m.getOrganizationId())
                    .filter(o -> o.getKind() == OrganizationKind.GROUP)
                    .ifPresent(o -> result.add(toResponse(o)));
        }
        return result;
    }

    @Transactional
    public GroupResponse create(GroupRequest request) {
        User tutor = currentTutor();
        long owned = myGroups().size();
        if (owned >= MAX_GROUPS_PER_TUTOR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can have at most " + MAX_GROUPS_PER_TUTOR + " groups");
        }
        Organization group = createGroup(tutor, request.name(), request.autoApprove() == null || request.autoApprove());
        auditService.logAs(tutor.getUsername(), tutor.getRole().name(), group.getId(), "GROUP_CREATED",
                "Organization", group.getId(), group.getName());
        return toResponse(group);
    }

    @Transactional
    public GroupResponse update(Long id, GroupRequest request) {
        Organization group = ownGroup(id);
        group.setName(request.name().trim());
        if (request.autoApprove() != null) {
            group.setAutoApprove(request.autoApprove());
        }
        organizationDao.save(group);
        auditService.log("GROUP_UPDATED", "Organization", id, group.getName());
        return toResponse(group);
    }

    /** A new invite code. The old one stops working at once. */
    @Transactional
    public GroupResponse regenerateCode(Long id) {
        Organization group = ownGroup(id);
        group.setOrgCode(newCode());
        organizationDao.save(group);
        auditService.log("GROUP_CODE_CHANGED", "Organization", id, group.getName());
        return toResponse(group);
    }

    private Organization ownGroup(Long id) {
        User tutor = currentTutor();
        if (!membershipDao.existsByUserIdAndOrganizationId(tutor.getId(), id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found");
        }
        Organization group = organizationDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
        if (group.getKind() != OrganizationKind.GROUP) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found");
        }
        return group;
    }

    private User currentTutor() {
        return userDao.findById(CurrentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));
    }

    private GroupResponse toResponse(Organization o) {
        return new GroupResponse(o.getId(), o.getName(), o.getOrgCode(), o.isAutoApprove(),
                userDao.countByOrganizationIdAndRole(o.getId(), Role.STUDENT), o.getCreatedAt());
    }

    private String newCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder("GRP-");
            for (int i = 0; i < 6; i++) {
                builder.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            code = builder.toString();
        } while (organizationDao.existsByOrgCode(code));
        return code;
    }
}
