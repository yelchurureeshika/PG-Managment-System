package com.stayease.stayease_backend.rent.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.booking.entity.Booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Entity
@Table(name = "rent_dues",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_rent_booking_month",
                columnNames = { "booking_id", "rent_month" }))
@Data
public class RentDues {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Booking booking;

    // First day of the billing month, e.g. 2026-12-01
    @Column(name = "rent_month", nullable = false)
    private LocalDate rentMonth;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal rentAmount;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal lateFee = BigDecimal.ZERO;

    // PENDING / PARTIALLY_PAID / PAID / OVERDUE
    @Column(nullable = false, length = 30)
    private String rentStatus = "PENDING";

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @JsonProperty("bookingId")
    public Long getBookingId() {
        return booking != null ? booking.getId() : null;
    }

    @JsonProperty("tenantId")
    public Long getTenantId() {
        return booking != null ? booking.getTenantId() : null;
    }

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