package com.stayease.stayease_backend.property_manager.Entity;


import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

import com.stayease.stayease_backend.User.Entity.Users;



@Entity
@Table(name = "property_managers")
@Data
public class PropertyManagers {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long propertyId;

    @ManyToOne
    @JoinColumn(name = "manager_id")
    private Users manager;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
