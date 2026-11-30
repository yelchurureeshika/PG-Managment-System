package com.stayease.stayease_backend.rent.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stayease.stayease_backend.rent.entity.RentDues;

public interface RentDuesRepository extends JpaRepository<RentDues, Long> {
    
    List<RentDues> findByBookingIdOrderByRentMonthDesc(Long bookingId);

    // booking.tenant.id -> all dues of one tenant, newest month first
    List<RentDues> findByBookingTenantIdOrderByRentMonthDesc(Long tenantId);

    boolean existsByBookingIdAndRentMonth(Long bookingId, LocalDate rentMonth);
}