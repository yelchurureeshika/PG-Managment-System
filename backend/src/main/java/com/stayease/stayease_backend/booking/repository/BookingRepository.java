package com.stayease.stayease_backend.booking.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stayease.stayease_backend.booking.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {
     List<Booking> findByTenantId(Long tenantId);

    List<Booking> findByBedId(Long bedId);

    // Overlap rule from the guide:
    // existing check-in < requested check-out AND existing check-out > requested check-in
    // Only PENDING and CONFIRMED bookings block a bed.
    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.bed.id = :bedId
              AND b.status IN ('PENDING', 'CONFIRMED')
              AND b.checkInDate < :checkOut
              AND b.checkOutDate > :checkIn
              AND b.id <> :excludeId
            """)
    long countOverlaps(@Param("bedId") Long bedId,
                       @Param("checkIn") LocalDate checkIn,
                       @Param("checkOut") LocalDate checkOut,
                       @Param("excludeId") Long excludeId);
}
