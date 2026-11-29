package com.stayease.stayease_backend.bed.repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stayease.stayease_backend.bed.entity.Bed;

import jakarta.persistence.LockModeType;

public interface  BedRepository extends JpaRepository<Bed, Long>{
     List<Bed> findByRoom_RoomId(Long roomId);

    boolean existsByRoom_RoomIdAndBedNumber(Long roomId, String bedNumber);

    long countByRoom_RoomId(Long roomId);

    List<Bed> findByStatus(String status);

    // Locks the bed row so two bookings for the same bed cannot run at the same time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Bed b WHERE b.id = :id")
    Optional<Bed> findByIdForUpdate(@Param("id") Long id);

    // Beds in a property with no PENDING/CONFIRMED booking overlapping the dates
    @Query("""
            SELECT b FROM Bed b
            WHERE b.room.property.id = :propertyId
              AND b.status = 'AVAILABLE'
              AND b.room.isActive = true
              AND NOT EXISTS (
                SELECT 1 FROM Booking bk
                WHERE bk.bed = b
                  AND bk.status IN ('PENDING', 'CONFIRMED')
                  AND bk.checkInDate < :checkOut
                  AND bk.checkOutDate > :checkIn)
            """)
    List<Bed> findAvailableBeds(@Param("propertyId") Long propertyId,
                                @Param("checkIn") LocalDate checkIn,
                                @Param("checkOut") LocalDate checkOut);
}
