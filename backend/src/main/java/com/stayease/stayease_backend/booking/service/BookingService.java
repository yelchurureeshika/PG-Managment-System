package com.stayease.stayease_backend.booking.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.bed.entity.Bed;
import com.stayease.stayease_backend.bed.repository.BedRepository;
import com.stayease.stayease_backend.booking.entity.Booking;
import com.stayease.stayease_backend.booking.repository.BookingRepository;

@Service
public class BookingService {
    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BedRepository bedRepository;

    // Allowed status changes
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            "PENDING", List.of("CONFIRMED", "REJECTED", "CANCELLED"),
            "CONFIRMED", List.of("CANCELLED", "COMPLETED"),
            "REJECTED", List.of(),
            "CANCELLED", List.of(),
            "COMPLETED", List.of());

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkInDate and checkOutDate are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkOutDate must be after checkInDate");
        }
    }

    private void validateAmount(BigDecimal amount, String name) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " cannot be negative");
        }
    }

    // Create booking. The bed row is locked first, so two requests for the same bed
    // run one after another. READ_COMMITTED lets the second request see the first
    // request's saved booking when it checks for overlap.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Booking saveBooking(Booking booking) {
        if (booking.getBed() == null || booking.getBed().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bed id is required");
        }
        if (booking.getTenant() == null || booking.getTenant().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tenant id is required");
        }

        // 2. bed exists (also locks the bed row)
        Bed bed = bedRepository.findByIdForUpdate(booking.getBed().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));

        // 1. tenant exists
        Users tenant = userRepository.findById(booking.getTenant().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        // 3. dates
        validateDates(booking.getCheckInDate(), booking.getCheckOutDate());
        validateAmount(booking.getMonthlyRentAtBooking(), "monthlyRentAtBooking");
        validateAmount(booking.getSecurityDeposit(), "securityDeposit");
        validateAmount(booking.getAdvanceAmount(), "advanceAmount");

        // 4. bed not under maintenance
        if ("MAINTENANCE".equals(bed.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bed is under maintenance");
        }

        // 5. overlapping PENDING / CONFIRMED booking
        if (bookingRepository.countOverlaps(bed.getId(),
                booking.getCheckInDate(), booking.getCheckOutDate(), 0L) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bed is already booked for these dates");
        }

        // 6. save as PENDING
        booking.setTenant(tenant);
        booking.setBed(bed);
        booking.setStatus("PENDING");
        if (booking.getMonthlyRentAtBooking() == null) {
            booking.setMonthlyRentAtBooking(bed.getMonthlyRent());
        }
        if (booking.getSecurityDeposit() == null) {
            booking.setSecurityDeposit(BigDecimal.ZERO);
        }
        if (booking.getAdvanceAmount() == null) {
            booking.setAdvanceAmount(BigDecimal.ZERO);
        }
        return bookingRepository.save(booking);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    public List<Booking> getBookingsByTenant(Long tenantId) {
        return bookingRepository.findByTenantId(tenantId);
    }

    public List<Booking> getBookingsByBed(Long bedId) {
        return bookingRepository.findByBedId(bedId);
    }

    // Update details only. Status changes go through updateBookingStatus.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Booking updateBooking(Long id, Booking updated) {
        Booking existing = getBookingById(id);

        if (!"PENDING".equals(existing.getStatus()) && !"CONFIRMED".equals(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only PENDING or CONFIRMED bookings can be edited");
        }

        bedRepository.findByIdForUpdate(existing.getBed().getId());   // lock the bed

        LocalDate checkIn = updated.getCheckInDate() != null
                ? updated.getCheckInDate() : existing.getCheckInDate();
        LocalDate checkOut = updated.getCheckOutDate() != null
                ? updated.getCheckOutDate() : existing.getCheckOutDate();
        validateDates(checkIn, checkOut);
        validateAmount(updated.getMonthlyRentAtBooking(), "monthlyRentAtBooking");
        validateAmount(updated.getSecurityDeposit(), "securityDeposit");
        validateAmount(updated.getAdvanceAmount(), "advanceAmount");

        if (bookingRepository.countOverlaps(existing.getBed().getId(),
                checkIn, checkOut, existing.getId()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bed is already booked for these dates");
        }

        existing.setCheckInDate(checkIn);
        existing.setCheckOutDate(checkOut);
        if (updated.getMonthlyRentAtBooking() != null) {
            existing.setMonthlyRentAtBooking(updated.getMonthlyRentAtBooking());
        }
        if (updated.getSecurityDeposit() != null) {
            existing.setSecurityDeposit(updated.getSecurityDeposit());
        }
        if (updated.getAdvanceAmount() != null) {
            existing.setAdvanceAmount(updated.getAdvanceAmount());
        }
        if (updated.getRemarks() != null) {
            existing.setRemarks(updated.getRemarks());
        }
        return bookingRepository.save(existing);
    }

    // Approve (CONFIRMED), reject (REJECTED) or cancel (CANCELLED), also COMPLETED
    public Booking updateBookingStatus(Long id, String newStatus) {
        if (!TRANSITIONS.containsKey(newStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status must be PENDING, CONFIRMED, REJECTED, CANCELLED or COMPLETED");
        }
        Booking existing = getBookingById(id);

        if (!TRANSITIONS.get(existing.getStatus()).contains(newStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change status from " + existing.getStatus() + " to " + newStatus);
        }
        existing.setStatus(newStatus);
        return bookingRepository.save(existing);
    }

    // Soft delete = cancel
    public String deleteBooking(Long id) {
        updateBookingStatus(id, "CANCELLED");
        return "Booking cancelled successfully";
    }
}
