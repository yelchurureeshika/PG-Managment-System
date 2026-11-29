package com.stayease.stayease_backend.booking.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.bed.entity.Bed;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "bookings")
@Data
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users tenant;

    @ManyToOne
    @JoinColumn(name = "bed_id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Bed bed;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private LocalDateTime bookingDate;

    private BigDecimal monthlyRentAtBooking;

    private BigDecimal securityDeposit;

    private BigDecimal advanceAmount;

    private String status = "PENDING";   // PENDING / CONFIRMED / REJECTED / CANCELLED / COMPLETED

    private String remarks;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @JsonProperty("tenantId")
    public Long getTenantId() {
        return tenant != null ? tenant.getId() : null;
    }

    @JsonProperty("bedId")
    public Long getBedId() {
        return bed != null ? bed.getId() : null;
    }

    @PrePersist
    public void onCreate() {
        bookingDate = LocalDateTime.now();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
