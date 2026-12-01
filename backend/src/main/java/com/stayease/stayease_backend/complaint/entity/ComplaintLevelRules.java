package com.stayease.stayease_backend.complaint.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

/**
 * SLA rule per complaint PRIORITY. "level" here is the priority
 * (LOW / MEDIUM / HIGH / URGENT), NOT the escalation stage 1/2/3.
 * Durations are stored as integer minutes (MySQL has no INTERVAL type).
 */
@Entity
@Table(name = "complaint_level_rules",
        uniqueConstraints = @UniqueConstraint(name = "uk_rule_level", columnNames = "level"))
@Data
public class ComplaintLevelRules {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "level", nullable = false, length = 20)
    private String level;

    // time allowed for first acknowledgement
    @Column(name = "response_time")
    private Integer responseTimeMinutes;

    // gap between reminders
    @Column(name = "reminder_interval")
    private Integer reminderIntervalMinutes;

    // target time to resolve
    @Column(name = "resolution_time")
    private Integer resolutionTimeMinutes;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}