package com.stayease.stayease_backend.notification.Service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.notification.Entity.Notifications;
import com.stayease.stayease_backend.notification.Repository.NotificationRepository;

import java.util.List;

@Service
public class NotificationService {

    @Autowired
    public NotificationRepository notificationRepository;

    @Autowired
    public UserRepository userRepository;

    // Save notification
    public Notifications saveNotification(Notifications notification) {

        Long userId = notification.getUser().getId();

        Users user = userRepository.findById(userId).orElse(null);

        if (user != null) {
            notification.setUser(user);
            return notificationRepository.save(notification);
        }

        return null;
    }

    // Get all notifications
    public List<Notifications> getAllNotifications() {
        return notificationRepository.findAll();
    }

    // Get notification by ID
    public Notifications getNotificationById(Long id) {
        return notificationRepository.findById(id).orElse(null);
    }

    // Update notification
    public Notifications updateNotification(Long id, Notifications notification) {

        Notifications existingNotification =
                notificationRepository.findById(id).orElse(null);

        if (existingNotification != null) {

            Long userId = notification.getUser().getId();

            Users user = userRepository.findById(userId).orElse(null);

            if (user != null) {
                existingNotification.setUser(user);
                existingNotification.setComplaintId(notification.getComplaintId());
                existingNotification.setTitle(notification.getTitle());
                existingNotification.setBody(notification.getBody());
                existingNotification.setType(notification.getType());
                existingNotification.setIsRead(notification.getIsRead());

                return notificationRepository.save(existingNotification);
            }
        }

        return null;
    }

    // Delete notification
    public String deleteNotification(Long id) {

        Notifications notification =
                notificationRepository.findById(id).orElse(null);

        if (notification != null) {
            notificationRepository.delete(notification);
            return "Notification deleted successfully";
        }

        return "Notification not found";
    }
}
