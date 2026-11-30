package com.stayease.stayease_backend.rent.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.stayease.stayease_backend.rent.entity.RentDues;

@Service
public class LateFeeService {

    @Value("${stayease.rent.due-day:5}")
    private int dueDay;

    // DAILY_FIXED / FIXED / PERCENTAGE
    @Value("${stayease.rent.late-fee-type:DAILY_FIXED}")
    private String lateFeeType;

    @Value("${stayease.rent.late-fee-amount:50}")
    private BigDecimal lateFeeAmount;

    // days after the due date before the late fee starts
    @Value("${stayease.rent.grace-days:0}")
    private int graceDays;

    // due day of the billing month (capped to the month's last day)
    public LocalDate calculateDueDate(LocalDate rentMonth) {
        YearMonth ym = YearMonth.from(rentMonth);
        return ym.atDay(Math.min(dueDay, ym.lengthOfMonth()));
    }

    // days that are charged: days past (dueDate + grace), never negative
    public long chargeableDays(LocalDate dueDate, LocalDate today) {
        long days = ChronoUnit.DAYS.between(dueDate, today) - graceDays;
        return Math.max(days, 0);
    }

    public BigDecimal calculateLateFee(BigDecimal rentAmount, LocalDate dueDate, LocalDate today) {
        long days = chargeableDays(dueDate, today);
        if (days == 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        BigDecimal fee;
        fee = switch (lateFeeType) {
            case "FIXED" -> lateFeeAmount;
            case "PERCENTAGE" -> rentAmount.multiply(lateFeeAmount)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            default -> lateFeeAmount.multiply(BigDecimal.valueOf(days));
        }; // DAILY_FIXED
        return fee.setScale(2, RoundingMode.HALF_UP);
    }

    // rent + late fee - paid, never below zero
    public BigDecimal calculateOutstandingAmount(RentDues due, BigDecimal paidAmount) {
        return due.getRentAmount().add(due.getLateFee()).subtract(paidAmount).max(BigDecimal.ZERO);
    }

    public String calculateStatus(RentDues due, BigDecimal paidAmount, LocalDate today) {
        if (calculateOutstandingAmount(due, paidAmount).signum() == 0) {
            return "PAID";
        }
        if (paidAmount.signum() > 0) {
            return "PARTIALLY_PAID";
        }
        return today.isAfter(due.getDueDate()) ? "OVERDUE" : "PENDING";
    }
}