package com.stayease.stayease_backend.rent.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.booking.repository.BookingRepository;
import com.stayease.stayease_backend.rent.entity.Payments;
import com.stayease.stayease_backend.rent.entity.RentDues;
import com.stayease.stayease_backend.rent.repository.PaymentsRepository;
import com.stayease.stayease_backend.rent.repository.RentDuesRepository;

@Service
public class PaymentService {

    private static final Set<String> METHODS = Set.of("CASH", "UPI", "BANK_TRANSFER", "CARD");
    private static final Set<String> STATUSES = Set.of("SUCCESS", "PENDING", "FAILED");

    @Autowired
    private PaymentsRepository paymentsRepository;

    @Autowired
    private RentDuesRepository rentDuesRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RentService rentService;

    @Autowired
    private LateFeeService lateFeeService;

    // Record a payment and update the rent due, all in one transaction
    @Transactional
    public Payments recordPayment(Payments request) {
        if (request.getRentDue() == null || request.getRentDue().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rent due id is required");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be greater than zero");
        }
        if (request.getPaymentMethod() == null || !METHODS.contains(request.getPaymentMethod())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "paymentMethod must be CASH, UPI, BANK_TRANSFER or CARD");
        }

        String status = request.getPaymentStatus() != null ? request.getPaymentStatus() : "SUCCESS";
        if (!STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "paymentStatus must be SUCCESS, PENDING or FAILED");
        }

        Users recordedBy = null;
        if (request.getRecordedBy() != null && request.getRecordedBy().getId() != null) {
            recordedBy = userRepository.findById(request.getRecordedBy().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "recordedBy user not found"));
        }

        RentDues due = rentDuesRepository.findById(request.getRentDue().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rent due not found"));

        // bring late fee and status up to date before checking the balance
        due = rentService.refresh(due);

        // balance checks apply only to money actually received
        if ("SUCCESS".equals(status)) {
            if ("PAID".equals(due.getRentStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This rent due is already fully paid");
            }
            BigDecimal paidSoFar = paymentsRepository.sumAmountByRentDueId(due.getId());
            BigDecimal outstanding = lateFeeService.calculateOutstandingAmount(due, paidSoFar);
            if (request.getAmount().compareTo(outstanding) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Amount is more than the outstanding balance of " + outstanding);
            }
        }

        // blank transaction id = no reference
        String txn = request.getTransactionId();
        if (txn != null && txn.isBlank()) {
            txn = null;
        }
        if (txn != null && paymentsRepository.existsByTransactionId(txn)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction id already recorded");
        }

        Payments payment = new Payments();
        payment.setRentDue(due);
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionId(txn);
        payment.setPaymentDate(request.getPaymentDate() != null
                ? request.getPaymentDate() : LocalDateTime.now());
        payment.setPaymentStatus(status);
        payment.setRecordedBy(recordedBy);
        Payments saved = paymentsRepository.save(payment);

        // recalculate status (PARTIALLY_PAID / PAID)
        rentService.refresh(due);
        return saved;
    }

    // Tenant's own payments (no login yet, so tenantId is passed in)
    public List<Payments> getMyPayments(Long tenantId) {
        return paymentsRepository.findByRentDueBookingTenantIdOrderByPaymentDateDesc(tenantId);
    }

    public List<Payments> getPaymentsByBooking(Long bookingId) {
        if (!bookingRepository.existsById(bookingId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found");
        }
        return paymentsRepository.findByRentDueBookingIdOrderByPaymentDateDesc(bookingId);
    }

    public List<Payments> getPaymentsByRentDue(Long rentDueId) {
        if (!rentDuesRepository.existsById(rentDueId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rent due not found");
        }
        return paymentsRepository.findByRentDueIdOrderByPaymentDateDesc(rentDueId);
    }

    // Receipt built from the saved payment (no extra table)
    public Map<String, Object> generateReceipt(Long paymentId) {
        Payments p = paymentsRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        if (!"SUCCESS".equals(p.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Receipt is only available for SUCCESS payments");
        }

        RentDues due = p.getRentDue();
        BigDecimal paidTotal = paymentsRepository.sumAmountByRentDueId(due.getId());

        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("receiptNumber", String.format("RCPT-%d-%06d", p.getPaymentDate().getYear(), p.getId()));
        receipt.put("paymentId", p.getId());
        receipt.put("tenantName", due.getBooking().getTenant().getFullName());
        receipt.put("bookingId", due.getBooking().getId());
        receipt.put("rentMonth", due.getRentMonth());
        receipt.put("amountPaid", p.getAmount());
        receipt.put("paymentMethod", p.getPaymentMethod());
        receipt.put("transactionId", p.getTransactionId());
        receipt.put("paymentDate", p.getPaymentDate());
        receipt.put("paymentStatus", p.getPaymentStatus());
        receipt.put("rentAmount", due.getRentAmount());
        receipt.put("lateFee", due.getLateFee());
        receipt.put("totalPaidForThisDue", paidTotal);
        receipt.put("outstandingBalance", lateFeeService.calculateOutstandingAmount(due, paidTotal));
        receipt.put("rentStatus", due.getRentStatus());
        return receipt;
    }
}