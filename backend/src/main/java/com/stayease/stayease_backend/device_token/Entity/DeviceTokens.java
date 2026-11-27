package com.stayease.stayease_backend.device_token.Entity;


import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

import com.stayease.stayease_backend.User.Entity.Users;



@Entity
@Table(name = "device_tokens")
@Data
public class DeviceTokens {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private Users user;

    @Column(columnDefinition = "TEXT")
    private String fcmToken;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
