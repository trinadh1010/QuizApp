package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.NotificationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.model.Notification;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/** Creates notifications for other users and lets a user read their own. */
@Service
public class NotificationService {

    @Autowired private NotificationDao notificationDao;
    @Autowired private UserDao userDao;

    /** Never breaks the action that triggered it. */
    public void notify(Long userId, String type, String title, String message, String link) {
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType(type);
            n.setTitle(limit(title, 250));
            n.setMessage(limit(message, 990));
            n.setLink(link);
            notificationDao.save(n);
        } catch (RuntimeException e) {
            // ignore
        }
    }

    /** All owners (ADMIN / TUTOR) of an organization or group. */
    public void notifyOwners(Long organizationId, String type, String title, String message, String link) {
        for (User owner : userDao.findByOrganizationIdAndRoleIn(organizationId, List.of(Role.ADMIN, Role.TUTOR))) {
            notify(owner.getId(), type, title, message, link);
        }
    }

    public void notifySuperAdmins(String type, String title, String message, String link) {
        for (User admin : userDao.findByRole(Role.SUPER_ADMIN)) {
            notify(admin.getId(), type, title, message, link);
        }
    }

    // ---------- the logged-in user's own notifications ----------

    @Transactional(readOnly = true)
    public List<Notification> mine() {
        return notificationDao.findTop50ByUserIdOrderByCreatedAtDesc(CurrentUser.get().getId());
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationDao.countByUserIdAndReadFalse(CurrentUser.get().getId());
    }

    @Transactional
    public void markRead(Long id) {
        Notification n = notificationDao.findByIdAndUserId(id, CurrentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        n.setRead(true);
        notificationDao.save(n);
    }

    @Transactional
    public void markAllRead() {
        notificationDao.markAllRead(CurrentUser.get().getId());
        // keep the table small: forget notifications older than 90 days
        notificationDao.deleteOlderThan(LocalDateTime.now().minusDays(90));
    }

    private String limit(String value, int max) {
        return value != null && value.length() > max ? value.substring(0, max) : value;
    }
}
