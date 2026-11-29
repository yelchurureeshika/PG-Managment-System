package com.stayease.stayease_backend.bed.service;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.bed.entity.Bed;
import com.stayease.stayease_backend.bed.repository.BedRepository;
import com.stayease.stayease_backend.room.entity.Room;
import com.stayease.stayease_backend.room.repository.RoomRepository;

@Service
public class BedService {

    @Autowired
    private BedRepository bedRepository;

    @Autowired
    private RoomRepository roomRepository;

    private void validateStatus(String status) {
        if (!"AVAILABLE".equals(status) && !"MAINTENANCE".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status must be AVAILABLE or MAINTENANCE");
        }
    }

    private void validateRent(BigDecimal rent) {
        if (rent == null || rent.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Monthly rent is required and cannot be negative");
        }
    }

    // Create bed
    public Bed saveBed(Bed bed) {
        if (bed.getRoom() == null || bed.getRoom().getRoomId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room id is required");
        }
        if (bed.getBedNumber() == null || bed.getBedNumber().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bed number is required");
        }
        validateRent(bed.getMonthlyRent());

        if (bed.getStatus() == null) {
            bed.setStatus("AVAILABLE");
        }
        validateStatus(bed.getStatus());

        Room room = roomRepository.findById(bed.getRoom().getRoomId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));

        if (Boolean.FALSE.equals(room.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room is not active");
        }
        if (bedRepository.existsByRoom_RoomIdAndBedNumber(room.getRoomId(), bed.getBedNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bed number already exists in this room");
        }
        if (room.getCapacity() != null
                && bedRepository.countByRoom_RoomId(room.getRoomId()) >= room.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room capacity reached (" + room.getCapacity() + " beds)");
        }

        bed.setRoom(room);
        return bedRepository.save(bed);
    }

    public List<Bed> getAllBeds() {
        return bedRepository.findAll();
    }

    public Bed getBedById(Long id) {
        return bedRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));
    }

    public List<Bed> getBedsByRoom(Long roomId) {
        return bedRepository.findByRoom_RoomId(roomId);
    }

    // Beds not under maintenance. Date-range check is added with the Booking module.
      public List<Bed> getAvailableBeds(Long propertyId, LocalDate checkIn, LocalDate checkOut) {
        // no filters: just beds that are not under maintenance
        if (propertyId == null && checkIn == null && checkOut == null) {
            return bedRepository.findByStatus("AVAILABLE");
        }
        if (propertyId == null || checkIn == null || checkOut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "propertyId, checkInDate and checkOutDate are all required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkOutDate must be after checkInDate");
        }
        return bedRepository.findAvailableBeds(propertyId, checkIn, checkOut);
    }

    public Bed updateBed(Long id, Bed updated) {
        Bed existing = getBedById(id);

        if (updated.getBedNumber() != null
                && !updated.getBedNumber().equals(existing.getBedNumber())) {
            if (bedRepository.existsByRoom_RoomIdAndBedNumber(
                    existing.getRoom().getRoomId(), updated.getBedNumber())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Bed number already exists in this room");
            }
            existing.setBedNumber(updated.getBedNumber());
        }
        if (updated.getMonthlyRent() != null) {
            validateRent(updated.getMonthlyRent());
            existing.setMonthlyRent(updated.getMonthlyRent());
        }
        if (updated.getStatus() != null) {
            validateStatus(updated.getStatus());
            existing.setStatus(updated.getStatus());
        }
        return bedRepository.save(existing);
    }

    public Bed updateBedStatus(Long id, String status) {
        validateStatus(status);
        Bed existing = getBedById(id);
        existing.setStatus(status);
        return bedRepository.save(existing);
    }

    // The table has no is_active column, so "deactivate" = MAINTENANCE (blocks new bookings)
    public String deleteBed(Long id) {
        Bed existing = getBedById(id);
        existing.setStatus("MAINTENANCE");
        bedRepository.save(existing);
        return "Bed deactivated successfully";
    }
    
}
