package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.MembershipDao;
import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dto.WorkspaceInfo;
import com.trinadh.quizapp.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Who belongs to which organization or group. */
@Service
public class MembershipService {

    /** Permissions a new teacher gets when the owner does not choose any. */
    public static final Set<Permission> DEFAULT_TEACHER_PERMISSIONS =
            EnumSet.of(Permission.CREATE_QUIZ, Permission.MANAGE_QUESTIONS, Permission.VIEW_RESULTS);

    @Autowired private MembershipDao membershipDao;
    @Autowired private OrganizationDao organizationDao;

    /** Creates the membership (or returns the existing one). */
    @Transactional
    public Membership add(Long userId, Long organizationId, Set<Permission> permissions) {
        Membership membership = membershipDao.findByUserIdAndOrganizationId(userId, organizationId).orElse(null);
        if (membership == null) {
            membership = new Membership();
            membership.setUserId(userId);
            membership.setOrganizationId(organizationId);
        }
        membership.setActive(true);
        if (permissions != null) {
            membership.setPermissions(permissions.isEmpty()
                    ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions));
        }
        return membershipDao.save(membership);
    }

    /** True when the user is a member of the organization (active or not). */
    @Transactional(readOnly = true)
    public boolean isMember(Long userId, Long organizationId) {
        return membershipDao.existsByUserIdAndOrganizationId(userId, organizationId);
    }

    /** The organizations and groups the user can work in right now (active membership, ACTIVE organization). */
    @Transactional(readOnly = true)
    public List<Organization> usableOrganizations(Long userId) {
        List<Organization> result = new ArrayList<>();
        for (Membership membership : membershipDao.findByUserIdOrderByIdAsc(userId)) {
            if (!membership.isActive()) {
                continue;
            }
            organizationDao.findById(membership.getOrganizationId())
                    .filter(o -> o.getStatus() == OrganizationStatus.ACTIVE)
                    .ifPresent(result::add);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceInfo> workspaces(User user) {
        List<WorkspaceInfo> result = new ArrayList<>();
        for (Organization o : usableOrganizations(user.getId())) {
            result.add(new WorkspaceInfo(o.getId(), o.getName(), o.getOrgCode(), o.getKind()));
        }
        return result;
    }

    /** The preferred workspace if usable, otherwise the one used last time, otherwise the first usable one. */
    @Transactional(readOnly = true)
    public Organization chooseWorkspace(User user, Long preferredId) {
        List<Organization> usable = usableOrganizations(user.getId());
        for (Long wanted : new Long[]{preferredId, user.getLastOrganizationId()}) {
            if (wanted == null) {
                continue;
            }
            for (Organization o : usable) {
                if (o.getId().equals(wanted)) {
                    return o;
                }
            }
        }
        return usable.isEmpty() ? null : usable.get(0);
    }

    /** The organization of an organization owner (ADMIN). Null when there is none. */
    @Transactional(readOnly = true)
    public Organization firstOrganizationOf(Long userId) {
        for (Membership membership : membershipDao.findByUserIdOrderByIdAsc(userId)) {
            Organization organization = organizationDao.findById(membership.getOrganizationId()).orElse(null);
            if (organization != null) {
                return organization;
            }
        }
        return null;
    }

    /** Removes a member completely: membership and course links. Their quizzes and results stay. */
    @Transactional
    public void remove(Long userId, Long organizationId) {
        membershipDao.findByUserIdAndOrganizationId(userId, organizationId).ifPresent(membershipDao::delete);
        membershipDao.removeFromCourseTeachers(userId, organizationId);
        membershipDao.removeFromCourseStudents(userId, organizationId);
    }
}
