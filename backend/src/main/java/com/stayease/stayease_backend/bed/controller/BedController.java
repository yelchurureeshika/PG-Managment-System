package com.stayease.stayease_backend.bed.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.bed.entity.Bed;
import com.stayease.stayease_backend.bed.service.BedService;

@RestController
@RequestMapping("/api")
@CrossOrigin("*")
public class BedController {

    @Autowired
    private BedService bedService;

    @PostMapping("/beds")
    public Bed saveBed(@RequestBody Bed bed) {
        return bedService.saveBed(bed);
    }

    @GetMapping("/beds")
    public List<Bed> getAllBeds() {
        return bedService.getAllBeds();
    }

      @GetMapping("/beds/available")
    public List<Bed> getAvailableBeds(
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate) {
        return bedService.getAvailableBeds(propertyId, checkInDate, checkOutDate);
    }

    @GetMapping("/beds/{id}")
    public Bed getBedById(@PathVariable Long id) {
        return bedService.getBedById(id);
    }

    @GetMapping("/rooms/{roomId}/beds")
    public List<Bed> getBedsByRoom(@PathVariable Long roomId) {
        return bedService.getBedsByRoom(roomId);
    }

    @PutMapping("/beds/{id}")
    public Bed updateBed(@PathVariable Long id, @RequestBody Bed bed) {
        return bedService.updateBed(id, bed);
    }

    @PatchMapping("/beds/{id}/status")
    public Bed updateBedStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        return bedService.updateBedStatus(id, status);
    }

    @DeleteMapping("/beds/{id}")
    public String deleteBed(@PathVariable Long id) {
        return bedService.deleteBed(id);
    }
    
}
