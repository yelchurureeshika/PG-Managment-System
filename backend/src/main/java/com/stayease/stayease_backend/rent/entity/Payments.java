package com.stayease.stayease_backend.rent.entity;

import java.math.BigDecimal;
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
@Table(name = "payments")
@Data
public class Payments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "rent_due_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private RentDues rentDue;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    // CASH / UPI / BANK_TRANSFER / CARD
    @Column(length = 30, nullable = false)
    private String paymentMethod;

    // unique when present (MySQL allows many NULLs in a unique column)
    @Column(length = 100, unique = true)
    private String transactionId;

    private LocalDateTime paymentDate;

    // SUCCESS / PENDING / FAILED. Only SUCCESS counts towards the rent due.
    @Column(length = 30, nullable = false,
            columnDefinition = "VARCHAR(30) NOT NULL DEFAULT 'SUCCESS'")
    private String paymentStatus = "SUCCESS";

    // Owner/admin who recorded the payment (optional)
    @ManyToOne
    @JoinColumn(name = "recorded_by")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users recordedBy;

    private LocalDateTime createdAt;

    @JsonProperty("rentDueId")
    public Long getRentDueId() {
        return rentDue != null ? rentDue.getId() : null;
    }

    @JsonProperty("bookingId")
    public Long getBookingId() {
        return rentDue != null ? rentDue.getBookingId() : null;
    }

    @JsonProperty("tenantId")
    public Long getTenantId() {
        return rentDue != null ? rentDue.getTenantId() : null;
    }

    @JsonProperty("recordedById")
    public Long getRecordedById() {
        return recordedBy != null ? recordedBy.getId() : null;
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}