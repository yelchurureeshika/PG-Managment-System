package com.stayease.stayease_backend.notification.Entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

import com.stayease.stayease_backend.User.Entity.Users;

@Entity
@Table(name = "notifications")
@Data
public class Notifications {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private Users user;

    private Long complaintId;
    private String title;

    @Column(columnDefinition = "TEXT")
    private String body;

    private String type;

    private Boolean isRead = false;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
