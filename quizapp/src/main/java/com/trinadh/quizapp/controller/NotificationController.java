package com.trinadh.quizapp.controller;

import com.trinadh.quizapp.model.Notification;
import com.trinadh.quizapp.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** The notification bell. Every signed-in user sees only their own notifications. */
@RestController
@RequestMapping("/Notifications")
public class NotificationController {

    @Autowired
    private NotificationService service;

    @GetMapping
    public List<Notification> list() {
        return service.mine();
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread() {
        return Map.of("count", service.unreadCount());
    }

    @PostMapping("/{id}/read")
    public Map<String, String> read(@PathVariable Long id) {
        service.markRead(id);
        return Map.of("message", "OK");
    }

    @PostMapping("/read-all")
    public Map<String, String> readAll() {
        service.markAllRead();
        return Map.of("message", "OK");
    }
}
