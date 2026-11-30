package com.stayease.stayease_backend.rent.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stayease.stayease_backend.rent.entity.Payments;

public interface PaymentsRepository extends JpaRepository<Payments, Long> {

    List<Payments> findByRentDueIdOrderByPaymentDateDesc(Long rentDueId);

    List<Payments> findByRentDueBookingIdOrderByPaymentDateDesc(Long bookingId);

    List<Payments> findByRentDueBookingTenantIdOrderByPaymentDateDesc(Long tenantId);

    boolean existsByTransactionId(String transactionId);

    // only SUCCESS payments count
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payments p " +
           "WHERE p.rentDue.id = :rentDueId AND p.paymentStatus = 'SUCCESS'")
    BigDecimal sumAmountByRentDueId(@Param("rentDueId") Long rentDueId);
}