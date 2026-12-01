package com.stayease.stayease_backend.complaint.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.properties.entity.Properties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "complaints")
@Data
public class Complaints {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users tenant;

    @ManyToOne
    @JoinColumn(name = "property_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Properties property;

    @Column(nullable = false, length = 150)
    private String complaintTitle;

    @Column(length = 50)
    private String category;

    @Column(columnDefinition = "TEXT")
    private String description;

    // LOW / MEDIUM / HIGH / URGENT
    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    // OPEN / ASSIGNED / IN_PROGRESS / RESOLVED / CLOSED
    @Column(nullable = false, length = 30)
    private String complaintStatus = "OPEN";

    // owner/manager handling the complaint (nullable until assigned)
    @ManyToOne
    @JoinColumn(name = "assigned_to")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users assignedTo;

    private LocalDateTime createdAt;

    private LocalDateTime resolvedAt;

    private LocalDateTime resolutionDeadline;

    @JsonProperty("tenantId")
    public Long getTenantId() {
        return tenant != null ? tenant.getId() : null;
    }

    @JsonProperty("propertyId")
    public Long getPropertyId() {
        return property != null ? property.getId() : null;
    }

    @JsonProperty("assignedToId")
    public Long getAssignedToId() {
        return assignedTo != null ? assignedTo.getId() : null;
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}