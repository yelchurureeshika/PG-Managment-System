package com.stayease.stayease_backend.rent.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.booking.entity.Booking;
import com.stayease.stayease_backend.booking.repository.BookingRepository;
import com.stayease.stayease_backend.notification.Entity.Notifications;
import com.stayease.stayease_backend.notification.Service.NotificationService;
import com.stayease.stayease_backend.rent.entity.RentDues;
import com.stayease.stayease_backend.rent.repository.PaymentsRepository;
import com.stayease.stayease_backend.rent.repository.RentDuesRepository;

@Service
public class RentService {

    @Autowired
    private RentDuesRepository rentDuesRepository;

    @Autowired
    private PaymentsRepository paymentsRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private LateFeeService lateFeeService;

    @Autowired
    private NotificationService notificationService;

    // Total of SUCCESS payments for this rent due
    private BigDecimal getPaidAmount(RentDues due) {
        return paymentsRepository.sumAmountByRentDueId(due.getId());
    }

    // Create one rent due for a CONFIRMED booking and a billing month
    @Transactional
    public RentDues generateRentDue(RentDues request) {
        if (request.getBooking() == null || request.getBooking().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking id is required");
        }
        if (request.getRentMonth() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rentMonth is required");
        }

        Booking booking = bookingRepository.findById(request.getBooking().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        // only approved bookings pay rent
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Rent can only be generated for CONFIRMED bookings (current: " + booking.getStatus() + ")");
        }

        // always store the first day of the month
        LocalDate rentMonth = request.getRentMonth().withDayOfMonth(1);

        // month must be inside the stay
        if (rentMonth.isBefore(booking.getCheckInDate().withDayOfMonth(1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rentMonth is before the check-in month");
        }
        if (rentMonth.isAfter(booking.getCheckOutDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rentMonth is after the check-out date");
        }

        // one due per booking per month
        if (rentDuesRepository.existsByBookingIdAndRentMonth(booking.getId(), rentMonth)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Rent due already exists for this booking and month");
        }

        BigDecimal rentAmount = request.getRentAmount() != null
                ? request.getRentAmount() : booking.getMonthlyRentAtBooking();
        if (rentAmount == null || rentAmount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rentAmount must be greater than zero");
        }

        RentDues due = new RentDues();
        due.setBooking(booking);
        due.setRentMonth(rentMonth);
        due.setRentAmount(rentAmount);
        due.setDueDate(request.getDueDate() != null
                ? request.getDueDate() : lateFeeService.calculateDueDate(rentMonth));
        due.setLateFee(BigDecimal.ZERO);
        due.setRentStatus("PENDING");

        RentDues saved = rentDuesRepository.save(due);
        notifyTenant(saved, booking);
        return refresh(saved);
    }

    // Tenant's own dues (no login yet, so tenantId is passed in)
    @Transactional
    public List<RentDues> getMyRentDues(Long tenantId) {
        List<RentDues> dues = rentDuesRepository.findByBookingTenantIdOrderByRentMonthDesc(tenantId);
        dues.forEach(this::refresh);
        return dues;
    }

    @Transactional
    public List<RentDues> getRentDuesByBooking(Long bookingId) {
        if (!bookingRepository.existsById(bookingId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found");
        }
        List<RentDues> dues = rentDuesRepository.findByBookingIdOrderByRentMonthDesc(bookingId);
        dues.forEach(this::refresh);
        return dues;
    }

    @Transactional
    public RentDues getRentDueById(Long id) {
        RentDues due = rentDuesRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rent due not found"));
        return refresh(due);
    }

    // Adjust rent amount and/or due date. A PAID due is locked.
    @Transactional
    public RentDues updateRentDue(Long id, RentDues updated) {
        RentDues existing = rentDuesRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rent due not found"));

        if ("PAID".equals(existing.getRentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A PAID rent due cannot be changed");
        }
        if (updated.getRentAmount() != null) {
            if (updated.getRentAmount().signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rentAmount must be greater than zero");
            }
            existing.setRentAmount(updated.getRentAmount());
        }
        if (updated.getDueDate() != null) {
            existing.setDueDate(updated.getDueDate());
        }
        return refresh(existing);
    }

    // Recalculate late fee and status as of today, then save.
    // Called after every read/write so the response is always current.
    // Also called by PaymentService after a payment is recorded.
    public RentDues refresh(RentDues due) {
        LocalDate today = LocalDate.now();
        BigDecimal paid = getPaidAmount(due);

        if (!"PAID".equals(due.getRentStatus())) {   // late fee is frozen once paid
            due.setLateFee(lateFeeService.calculateLateFee(due.getRentAmount(), due.getDueDate(), today));
        }
        due.setRentStatus(lateFeeService.calculateStatus(due, paid, today));
        return rentDuesRepository.save(due);
    }

    // Best effort: a notification problem must never block rent generation
    private void notifyTenant(RentDues due, Booking booking) {
        try {
            Notifications n = new Notifications();
            n.setUser(booking.getTenant());
            n.setTitle("Rent due");
            n.setBody("Rent of " + due.getRentAmount() + " for " + due.getRentMonth().getMonth()
                    + " " + due.getRentMonth().getYear() + " is due on " + due.getDueDate());
            n.setType("RENT_DUE");
            notificationService.saveNotification(n);
        } catch (Exception ignored) {
        }
    }
}