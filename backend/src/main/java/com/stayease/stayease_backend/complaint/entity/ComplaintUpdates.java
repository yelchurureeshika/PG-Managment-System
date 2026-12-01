package com.stayease.stayease_backend.complaint.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.User.Entity.Users;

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
@Table(name = "complaint_updates")
@Data
public class ComplaintUpdates {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "complaint_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Complaints complaint;

    // null when the update was made by the system (scheduler)
    @ManyToOne
    @JoinColumn(name = "updated_by")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users updatedBy;

    @Column(length = 30)
    private String oldStatus;

    @Column(length = 30)
    private String newStatus;

    @Column(columnDefinition = "TEXT")
    private String updateMessage;

    private LocalDateTime createdAt;

    @JsonProperty("complaintId")
    public Long getComplaintId() {
        return complaint != null ? complaint.getId() : null;
    }

    @JsonProperty("updatedById")
    public Long getUpdatedById() {
        return updatedBy != null ? updatedBy.getId() : null;
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}