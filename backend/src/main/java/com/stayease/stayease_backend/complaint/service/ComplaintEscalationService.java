package com.stayease.stayease_backend.complaint.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.complaint.entity.ComplaintLevelRules;
import com.stayease.stayease_backend.complaint.entity.ComplaintUpdates;
import com.stayease.stayease_backend.complaint.entity.Complaints;
import com.stayease.stayease_backend.complaint.repository.ComplaintLevelRulesRepository;
import com.stayease.stayease_backend.complaint.repository.ComplaintUpdatesRepository;
import com.stayease.stayease_backend.complaint.repository.ComplaintsRepository;

/**
 * Reminders and escalation. Called by ComplaintEscalationScheduler.
 *
 * Not accepted yet (OPEN / ASSIGNED):
 *   Level 1  age >= rule.responseTime            -> tell the owner to acknowledge (once)
 *   Level 2  after Level 1, every reminderInterval -> reminder to the owner
 *   Level 3  age >= stayease.complaint.admin-escalation-minutes (default 10 days) -> Admin (once)
 * In progress:
 *   resolution deadline passed -> reminder to the owner every reminderInterval
 *
 * Every action is saved as a complaint_updates row starting with a marker text.
 * That row is what stops the same email/notification being sent again, even after a restart.
 * Priority (LOW..URGENT) and escalation level (1/2/3) are separate things.
 */
@Service
public class ComplaintEscalationService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintEscalationService.class);

    public static final String ESCALATION_L1 = "[ESCALATION-L1]";
    public static final String REMINDER = "[REMINDER]";
    public static final String ESCALATION_L3 = "[ESCALATION-L3]";

    // 10 days = 14400 minutes. Use a small number (e.g. 3) while testing.
    @Value("${stayease.complaint.admin-escalation-minutes:14400}")
    private long adminEscalationMinutes;

    @Autowired
    private ComplaintsRepository complaintsRepository;

    @Autowired
    private ComplaintUpdatesRepository updatesRepository;

    @Autowired
    private ComplaintLevelRulesRepository rulesRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ComplaintService complaintService;

    @Transactional
    public void checkAll() {
        LocalDateTime now = LocalDateTime.now();
        List<Complaints> active = complaintsRepository.findByComplaintStatusIn(
                List.of("OPEN", "ASSIGNED", "IN_PROGRESS"));   // RESOLVED / CLOSED are never touched

        for (Complaints c : active) {
            try {
                process(c, now);
            } catch (Exception e) {
                log.warn("Escalation check failed for complaint {}: {}", c.getId(), e.getClass().getSimpleName());
            }
        }
    }

    private void process(Complaints c, LocalDateTime now) {
        ComplaintLevelRules rule = rulesRepository.findByLevel(c.getPriority()).orElse(null);
        if (rule == null || rule.getResponseTimeMinutes() == null) {
            return;   // no SLA rule for this priority
        }
        String status = c.getComplaintStatus();

        if ("IN_PROGRESS".equals(status)) {
            LocalDateTime deadline = c.getResolutionDeadline();
            if (deadline != null && now.isAfter(deadline)) {
                remindIfDue(c, rule, deadline, now,
                        "The resolution deadline has passed for complaint \"" + c.getComplaintTitle() + "\".");
            }
            return;
        }

        // OPEN / ASSIGNED: owner has not accepted yet
        long ageMinutes = Duration.between(c.getCreatedAt(), now).toMinutes();

        if (ageMinutes >= adminEscalationMinutes) {
            if (!updatesRepository.existsByComplaint_IdAndUpdateMessageStartingWith(c.getId(), ESCALATION_L3)) {
                escalateToAdmin(c);
            }
            return;   // Admin owns it now, stop owner reminders
        }

        if (ageMinutes >= rule.getResponseTimeMinutes()) {
            Optional<ComplaintUpdates> l1 = updatesRepository
                    .findFirstByComplaint_IdAndUpdateMessageStartingWithOrderByCreatedAtDesc(c.getId(), ESCALATION_L1);
            if (l1.isEmpty()) {
                sendLevel1(c);
            } else {
                remindIfDue(c, rule, l1.get().getCreatedAt(), now,
                        "Complaint \"" + c.getComplaintTitle() + "\" is still waiting for your acceptance.");
            }
        }
    }

    // Level 1: ask the owner to acknowledge
    private void sendLevel1(Complaints c) {
        boolean sent = complaintService.notifyUser(c.getAssignedTo(), c, "Complaint needs acknowledgement",
                "Please acknowledge complaint \"" + c.getComplaintTitle() + "\" (" + c.getPriority() + " priority).",
                "COMPLAINT_ESCALATION");
        if (sent) {   // mark as sent only when it really was sent
            complaintService.addHistory(c, null, c.getComplaintStatus(), c.getComplaintStatus(),
                    ESCALATION_L1 + " Owner reminded to acknowledge the complaint");
        }
    }

    // Level 2: repeat reminder every reminderInterval, counted from the last reminder (or "since")
    private void remindIfDue(Complaints c, ComplaintLevelRules rule, LocalDateTime since,
            LocalDateTime now, String text) {
        if (rule.getReminderIntervalMinutes() == null) {
            return;
        }
        LocalDateTime base = since;
        Optional<ComplaintUpdates> last = updatesRepository
                .findFirstByComplaint_IdAndUpdateMessageStartingWithOrderByCreatedAtDesc(c.getId(), REMINDER);
        if (last.isPresent() && last.get().getCreatedAt().isAfter(base)) {
            base = last.get().getCreatedAt();
        }
        if (now.isBefore(base.plusMinutes(rule.getReminderIntervalMinutes()))) {
            return;   // not due yet
        }
        boolean sent = complaintService.notifyUser(c.getAssignedTo(), c, "Complaint reminder", text,
                "COMPLAINT_REMINDER");
        if (sent) {
            complaintService.addHistory(c, null, c.getComplaintStatus(), c.getComplaintStatus(),
                    REMINDER + " Reminder sent to the owner");
        }
    }

    // Level 3: tell every Admin
    private void escalateToAdmin(Complaints c) {
        boolean sent = false;
        for (Users user : userRepository.findAll()) {
            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                sent |= complaintService.notifyUser(user, c, "Complaint escalated to Admin",
                        "Complaint \"" + c.getComplaintTitle() + "\" (" + c.getPriority()
                                + ") was not acted on in time.",
                        "COMPLAINT_ESCALATION");
            }
        }
        if (sent) {
            complaintService.addHistory(c, null, c.getComplaintStatus(), c.getComplaintStatus(),
                    ESCALATION_L3 + " Not acted on in time, escalated to Admin");
        }
    }
}