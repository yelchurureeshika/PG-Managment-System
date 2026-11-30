package com.stayease.stayease_backend.rent.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.rent.entity.RentDues;
import com.stayease.stayease_backend.rent.service.RentService;

@RestController
@RequestMapping("/api/rent-dues")
@CrossOrigin("*")
public class RentController {

    @Autowired
    private RentService rentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RentDues generateRentDue(@RequestBody RentDues rentDue) {
        return rentService.generateRentDue(rentDue);
    }

    // Tenant's own dues. No login yet, so pass ?tenantId=2
    @GetMapping("/my")
    public List<RentDues> getMyRentDues(@RequestParam Long tenantId) {
        return rentService.getMyRentDues(tenantId);
    }

    @GetMapping("/booking/{bookingId}")
    public List<RentDues> getRentDuesByBooking(@PathVariable Long bookingId) {
        return rentService.getRentDuesByBooking(bookingId);
    }

    @GetMapping("/{id}")
    public RentDues getRentDueById(@PathVariable Long id) {
        return rentService.getRentDueById(id);
    }

    @PutMapping("/{id}")
    public RentDues updateRentDue(@PathVariable Long id, @RequestBody RentDues rentDue) {
        return rentService.updateRentDue(id, rentDue);
    }
}