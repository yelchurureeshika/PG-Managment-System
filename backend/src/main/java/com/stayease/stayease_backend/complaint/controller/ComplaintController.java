package com.stayease.stayease_backend.complaint.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.complaint.entity.ComplaintUpdates;
import com.stayease.stayease_backend.complaint.entity.Complaints;
import com.stayease.stayease_backend.complaint.service.ComplaintService;

@RestController
@RequestMapping("/api/complaints")
@CrossOrigin("*")
public class ComplaintController {

    @Autowired
    private ComplaintService complaintService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Complaints createComplaint(@RequestBody Complaints complaint) {
        return complaintService.createComplaint(complaint);
    }

    // Tenant's own complaints. No login yet -> ?tenantId=5
    @GetMapping("/my")
    public List<Complaints> getMyComplaints(@RequestParam Long tenantId) {
        return complaintService.getMyComplaints(tenantId);
    }

    // Complaints assigned to this owner/manager -> ?ownerId=1
    @GetMapping("/owner")
    public List<Complaints> getOwnerComplaints(@RequestParam Long ownerId) {
        return complaintService.getOwnerComplaints(ownerId);
    }

    // Admin queue. ?escalatedOnly=true shows only complaints escalated to Admin
    @GetMapping("/admin")
    public List<Complaints> getAdminComplaints(@RequestParam(defaultValue = "false") boolean escalatedOnly) {
        return complaintService.getAdminComplaints(escalatedOnly);
    }

    @GetMapping("/{id}")
    public Complaints getComplaintById(@PathVariable Long id) {
        return complaintService.getComplaintById(id);
    }

    // The assigned owner accepts -> ?userId=1
    @PutMapping("/{id}/accept")
    public Complaints acceptComplaint(@PathVariable Long id, @RequestParam Long userId) {
        return complaintService.acceptComplaint(id, userId);
    }

    // body: {"status":"RESOLVED","message":"Fixed the tap"}   optional ?userId=1
    @PutMapping("/{id}/status")
    public Complaints updateStatus(@PathVariable Long id,
            @RequestBody Map<String, String> body,
            @RequestParam(required = false) Long userId) {
        return complaintService.updateStatus(id, body.get("status"), body.get("message"), userId);
    }

    @GetMapping("/{id}/updates")
    public List<ComplaintUpdates> getUpdates(@PathVariable Long id) {
        return complaintService.getUpdates(id);
    }

    // body: {"updateMessage":"...","newStatus":"IN_PROGRESS"}   optional ?userId=1
    @PostMapping("/{id}/updates")
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintUpdates addUpdate(@PathVariable Long id,
            @RequestBody ComplaintUpdates update,
            @RequestParam(required = false) Long userId) {
        return complaintService.addUpdate(id, update, userId);
    }
}