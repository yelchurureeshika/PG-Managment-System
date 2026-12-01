package com.stayease.stayease_backend.complaint.schedular;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.stayease.stayease_backend.complaint.service.ComplaintEscalationService;

// @EnableScheduling is here so the shared StayeaseBackendApplication class does not need to change
@Component
@EnableScheduling
public class ComplaintEscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ComplaintEscalationScheduler.class);

    @Autowired
    private ComplaintEscalationService escalationService;

    // runs every minute by default; change with stayease.complaint.scheduler-delay-ms
    @Scheduled(fixedDelayString = "${stayease.complaint.scheduler-delay-ms:60000}")
    public void run() {
        try {
            escalationService.checkAll();
        } catch (Exception e) {
            log.warn("Complaint escalation run failed: {}", e.getClass().getSimpleName());
        }
    }
}