package com.stayease.stayease_backend.complaint.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.complaint.entity.ComplaintLevelRules;
import com.stayease.stayease_backend.complaint.service.ComplaintService;

@RestController
@RequestMapping("/api/complaint-level-rules")
@CrossOrigin("*")
public class ComplaintLevelRulesController {

    @Autowired
    private ComplaintService complaintService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintLevelRules createRule(@RequestBody ComplaintLevelRules rule) {
        return complaintService.createRule(rule);
    }

    @GetMapping
    public List<ComplaintLevelRules> getRules() {
        return complaintService.getRules();
    }

    @PutMapping("/{id}")
    public ComplaintLevelRules updateRule(@PathVariable Long id, @RequestBody ComplaintLevelRules rule) {
        return complaintService.updateRule(id, rule);
    }
}