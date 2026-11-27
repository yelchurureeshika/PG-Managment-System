package com.stayease.stayease_backend.notification.Controller;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.notification.Entity.Notifications;
import com.stayease.stayease_backend.notification.Service.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    // Save notification
    @PostMapping
    public Notifications saveNotification(@RequestBody Notifications notification) {
        return notificationService.saveNotification(notification);
    }

    // Get all notifications
    @GetMapping
    public List<Notifications> getAllNotifications() {
        return notificationService.getAllNotifications();
    }

    // Get notification by ID
    @GetMapping("/{id}")
    public Notifications getNotificationById(@PathVariable Long id) {
        return notificationService.getNotificationById(id);
    }

    // Update notification
    @PutMapping("/{id}")
    public Notifications updateNotification(@PathVariable Long id, @RequestBody Notifications notification) {
        return notificationService.updateNotification(id, notification);
    }

    // Delete notification
    @DeleteMapping("/{id}")
    public String deleteNotification(@PathVariable Long id) {
        return notificationService.deleteNotification(id);
    }
}
