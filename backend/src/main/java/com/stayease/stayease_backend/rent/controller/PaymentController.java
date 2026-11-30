package com.stayease.stayease_backend.rent.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.rent.entity.Payments;
import com.stayease.stayease_backend.rent.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin("*")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payments recordPayment(@RequestBody Payments payment) {
        return paymentService.recordPayment(payment);
    }

    // Tenant's own payments. No login yet, so pass ?tenantId=2
    @GetMapping("/my")
    public List<Payments> getMyPayments(@RequestParam Long tenantId) {
        return paymentService.getMyPayments(tenantId);
    }

    @GetMapping("/booking/{bookingId}")
    public List<Payments> getPaymentsByBooking(@PathVariable Long bookingId) {
        return paymentService.getPaymentsByBooking(bookingId);
    }

    @GetMapping("/rent/{rentDueId}")
    public List<Payments> getPaymentsByRentDue(@PathVariable Long rentDueId) {
        return paymentService.getPaymentsByRentDue(rentDueId);
    }

    @GetMapping("/{id}/receipt")
    public Map<String, Object> getReceipt(@PathVariable Long id) {
        return paymentService.generateReceipt(id);
    }
}