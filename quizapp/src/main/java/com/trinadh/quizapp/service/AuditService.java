package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.AuditLogDao;
import com.trinadh.quizapp.model.AuditLog;
import com.trinadh.quizapp.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

/** Writes and reads the audit log. Logging never breaks the action it records. */
@Service
public class AuditService {

    @Autowired
    private AuditLogDao auditLogDao;

    /** Logs an action done by the currently logged-in user. */
    public void log(String action, String targetType, Object targetId, String details) {
        String actor = "system";
        String role = null;
        Long organizationId = null;

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            actor = user.getUsername();
            role = user.getRole().name();
            organizationId = user.getOrganizationId();
        }
        save(actor, role, organizationId, action, targetType, targetId, details);
    }

    /** Logs an action when nobody is logged in yet (login attempts, registrations) or on behalf of someone else. */
    public void logAs(String actor, String role, Long organizationId, String action,
                      String targetType, Object targetId, String details) {
        save(actor, role, organizationId, action, targetType, targetId, details);
    }

    private void save(String actor, String role, Long organizationId, String action,
                      String targetType, Object targetId, String details) {
        try {
            AuditLog entry = new AuditLog();
            entry.setActorUsername(actor);
            entry.setActorRole(role);
            entry.setOrganizationId(organizationId);
            entry.setAction(action);
            entry.setTargetType(targetType);
            entry.setTargetId(targetId == null ? null : String.valueOf(targetId));
            entry.setDetails(details != null && details.length() > 490 ? details.substring(0, 490) : details);
            auditLogDao.save(entry);
        } catch (RuntimeException e) {
            // Audit problems must not stop the real action
        }
    }

    public List<AuditLog> platformLogs() {
        return auditLogDao.findTop200ByOrderByCreatedAtDesc();
    }

    public List<AuditLog> organizationLogs(Long organizationId) {
        return auditLogDao.findTop100ByOrganizationIdOrderByCreatedAtDesc(organizationId);
    }
}
