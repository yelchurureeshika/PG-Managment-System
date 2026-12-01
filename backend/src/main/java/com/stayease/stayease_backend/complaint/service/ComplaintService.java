package com.stayease.stayease_backend.complaint.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.complaint.entity.ComplaintLevelRules;
import com.stayease.stayease_backend.complaint.entity.ComplaintUpdates;
import com.stayease.stayease_backend.complaint.entity.Complaints;
import com.stayease.stayease_backend.complaint.repository.ComplaintLevelRulesRepository;
import com.stayease.stayease_backend.complaint.repository.ComplaintUpdatesRepository;
import com.stayease.stayease_backend.complaint.repository.ComplaintsRepository;
import com.stayease.stayease_backend.notification.Entity.Notifications;
import com.stayease.stayease_backend.notification.Service.NotificationService;
import com.stayease.stayease_backend.properties.entity.Properties;
import com.stayease.stayease_backend.properties.repository.PropertiesRepository;

@Service
public class ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);

    private static final Set<String> PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "URGENT");

    // Allowed status changes
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            "OPEN", List.of("ASSIGNED", "IN_PROGRESS"),
            "ASSIGNED", List.of("IN_PROGRESS"),
            "IN_PROGRESS", List.of("RESOLVED"),
            "RESOLVED", List.of("CLOSED"),
            "CLOSED", List.of());

    @Autowired
    private ComplaintsRepository complaintsRepository;

    @Autowired
    private ComplaintUpdatesRepository updatesRepository;

    @Autowired
    private ComplaintLevelRulesRepository rulesRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PropertiesRepository propertiesRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private ComplaintEmailService emailService;

    // ---------------------------------------------------------------- complaints

    // Tenant raises a complaint. Status, assignment and timestamps are set here, not by the client.
    @Transactional
    public Complaints createComplaint(Complaints request) {
        if (request.getTenant() == null || request.getTenant().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tenant id is required");
        }
        if (request.getProperty() == null || request.getProperty().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Property id is required");
        }
        if (isBlank(request.getComplaintTitle())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "complaintTitle is required");
        }
        if (isBlank(request.getDescription())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "description is required");
        }
        String priority = request.getPriority() == null ? "MEDIUM" : request.getPriority().trim().toUpperCase();
        if (!PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "priority must be LOW, MEDIUM, HIGH or URGENT");
        }

        Users tenant = userRepository.findById(request.getTenant().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));
        Properties property = propertiesRepository.findById(request.getProperty().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));

        Complaints c = new Complaints();
        c.setTenant(tenant);
        c.setProperty(property);
        c.setComplaintTitle(request.getComplaintTitle().trim());
        c.setCategory(request.getCategory());
        c.setDescription(request.getDescription().trim());
        c.setPriority(priority);

        // assign to the property owner when there is one
        Users owner = property.getOwner();
        c.setAssignedTo(owner);
        c.setComplaintStatus(owner != null ? "ASSIGNED" : "OPEN");

        // resolution deadline from the SLA rule of this priority (if a rule exists)
        rulesRepository.findByLevel(priority).ifPresent(rule -> {
            if (rule.getResolutionTimeMinutes() != null) {
                c.setResolutionDeadline(LocalDateTime.now().plusMinutes(rule.getResolutionTimeMinutes()));
            }
        });

        Complaints saved = complaintsRepository.save(c);
        addHistory(saved, tenant, null, saved.getComplaintStatus(), "Complaint created");
        notifyUser(owner, saved, "New complaint",
                "A new " + priority + " priority complaint was raised: " + saved.getComplaintTitle(),
                "COMPLAINT_CREATED");
        return saved;
    }

    public List<Complaints> getMyComplaints(Long tenantId) {
        return complaintsRepository.findByTenant_IdOrderByCreatedAtDesc(tenantId);
    }

    public List<Complaints> getOwnerComplaints(Long ownerId) {
        return complaintsRepository.findByAssignedTo_IdOrderByCreatedAtDesc(ownerId);
    }

    // Admin queue: everything not closed, or only the ones escalated to admin
    public List<Complaints> getAdminComplaints(boolean escalatedOnly) {
        if (escalatedOnly) {
            return complaintsRepository.findEscalated(ComplaintEscalationService.ESCALATION_L3);
        }
        return complaintsRepository.findByComplaintStatusNotOrderByCreatedAtDesc("CLOSED");
    }

    public Complaints getComplaintById(Long id) {
        return complaintsRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
    }

    // The assigned owner/manager accepts the complaint -> IN_PROGRESS.
    // No login yet, so the acting user id is passed in.
    @Transactional
    public Complaints acceptComplaint(Long id, Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }
        Complaints c = getComplaintById(id);
        if (c.getAssignedTo() == null || !c.getAssignedTo().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the assigned owner/manager can accept this complaint");
        }
        if (!"OPEN".equals(c.getComplaintStatus()) && !"ASSIGNED".equals(c.getComplaintStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot accept a complaint that is " + c.getComplaintStatus());
        }
        applyStatus(c, "IN_PROGRESS", "Complaint accepted", c.getAssignedTo());
        return c;
    }

    @Transactional
    public Complaints updateStatus(Long id, String newStatus, String message, Long actorId) {
        String status = newStatus == null ? null : newStatus.trim().toUpperCase();
        if (status == null || !TRANSITIONS.containsKey(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "status must be OPEN, ASSIGNED, IN_PROGRESS, RESOLVED or CLOSED");
        }
        Complaints c = getComplaintById(id);
        applyStatus(c, status, isBlank(message) ? "Status changed to " + status : message, loadActor(actorId));
        return c;
    }

    // ------------------------------------------------------------- history / updates

    public List<ComplaintUpdates> getUpdates(Long complaintId) {
        getComplaintById(complaintId);   // 404 if missing
        return updatesRepository.findByComplaint_IdOrderByCreatedAtAsc(complaintId);
    }

    // Add a note, and optionally move the complaint to a new status.
    // oldStatus is always taken from the stored complaint, never from the request.
    @Transactional
    public ComplaintUpdates addUpdate(Long complaintId, ComplaintUpdates request, Long actorId) {
        Complaints c = getComplaintById(complaintId);
        Users actor = loadActor(actorId);

        String newStatus = request.getNewStatus() == null ? null : request.getNewStatus().trim().toUpperCase();
        if (isBlank(request.getUpdateMessage()) && newStatus == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "updateMessage or newStatus is required");
        }

        if (newStatus != null && !newStatus.equals(c.getComplaintStatus())) {
            if (!TRANSITIONS.containsKey(newStatus)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "newStatus must be OPEN, ASSIGNED, IN_PROGRESS, RESOLVED or CLOSED");
            }
            return applyStatus(c, newStatus,
                    isBlank(request.getUpdateMessage()) ? "Status changed to " + newStatus : request.getUpdateMessage(),
                    actor);
        }

        // note only, status stays the same
        ComplaintUpdates note = addHistory(c, actor, c.getComplaintStatus(), c.getComplaintStatus(),
                request.getUpdateMessage());
        notifyUser(c.getTenant(), c, "Update on your complaint", request.getUpdateMessage(), "COMPLAINT_UPDATE");
        return note;
    }

    // Change status, write the history row, tell the tenant. Returns the history row.
    private ComplaintUpdates applyStatus(Complaints c, String newStatus, String message, Users actor) {
        String old = c.getComplaintStatus();
        if (!TRANSITIONS.get(old).contains(newStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change status from " + old + " to " + newStatus);
        }
        c.setComplaintStatus(newStatus);
        if ("RESOLVED".equals(newStatus)) {
            c.setResolvedAt(LocalDateTime.now());
        }
        complaintsRepository.save(c);
        ComplaintUpdates row = addHistory(c, actor, old, newStatus, message);

        if ("RESOLVED".equals(newStatus)) {
            notifyUser(c.getTenant(), c, "Complaint resolved",
                    "Your complaint \"" + c.getComplaintTitle() + "\" was resolved. Please confirm.",
                    "COMPLAINT_RESOLVED");
        } else {
            notifyUser(c.getTenant(), c, "Complaint updated",
                    "Your complaint \"" + c.getComplaintTitle() + "\" is now " + newStatus + ".",
                    "COMPLAINT_UPDATE");
        }
        return row;
    }

    // Used here and by the escalation scheduler (actor = null means "system")
    public ComplaintUpdates addHistory(Complaints c, Users by, String oldStatus, String newStatus, String message) {
        ComplaintUpdates u = new ComplaintUpdates();
        u.setComplaint(c);
        u.setUpdatedBy(by);
        u.setOldStatus(oldStatus);
        u.setNewStatus(newStatus);
        u.setUpdateMessage(message);
        return updatesRepository.save(u);
    }

    // In-app notification (shared NotificationService) + email. Best effort.
    // Returns true only when the in-app notification was saved.
    public boolean notifyUser(Users user, Complaints c, String title, String body, String type) {
        if (user == null) {
            return false;
        }
        boolean saved = false;
        try {
            Notifications n = new Notifications();
            n.setUser(user);
            n.setComplaintId(c.getId());
            n.setTitle(title);
            n.setBody(body);
            n.setType(type);
            saved = notificationService.saveNotification(n) != null;
        } catch (Exception e) {
            log.warn("Notification failed for user id {}: {}", user.getId(), e.getClass().getSimpleName());
        }
        emailService.sendEmail(user, title, body);
        return saved;
    }

    // ------------------------------------------------------------------ SLA rules

    @Transactional
    public ComplaintLevelRules createRule(ComplaintLevelRules request) {
        String level = normalizeLevel(request.getLevel());
        if (request.getResponseTimeMinutes() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "responseTimeMinutes is required");
        }
        validateMinutes(request.getResponseTimeMinutes(), "responseTimeMinutes");
        validateMinutes(request.getReminderIntervalMinutes(), "reminderIntervalMinutes");
        validateMinutes(request.getResolutionTimeMinutes(), "resolutionTimeMinutes");
        if (rulesRepository.existsByLevel(level)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A rule for " + level + " already exists");
        }
        ComplaintLevelRules rule = new ComplaintLevelRules();
        rule.setLevel(level);
        rule.setResponseTimeMinutes(request.getResponseTimeMinutes());
        rule.setReminderIntervalMinutes(request.getReminderIntervalMinutes());
        rule.setResolutionTimeMinutes(request.getResolutionTimeMinutes());
        return rulesRepository.save(rule);
    }

    public List<ComplaintLevelRules> getRules() {
        return rulesRepository.findAll();
    }

    @Transactional
    public ComplaintLevelRules updateRule(Long id, ComplaintLevelRules request) {
        ComplaintLevelRules rule = rulesRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rule not found"));

        if (request.getLevel() != null) {
            String level = normalizeLevel(request.getLevel());
            if (!level.equals(rule.getLevel()) && rulesRepository.existsByLevel(level)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A rule for " + level + " already exists");
            }
            rule.setLevel(level);
        }
        if (request.getResponseTimeMinutes() != null) {
            validateMinutes(request.getResponseTimeMinutes(), "responseTimeMinutes");
            rule.setResponseTimeMinutes(request.getResponseTimeMinutes());
        }
        if (request.getReminderIntervalMinutes() != null) {
            validateMinutes(request.getReminderIntervalMinutes(), "reminderIntervalMinutes");
            rule.setReminderIntervalMinutes(request.getReminderIntervalMinutes());
        }
        if (request.getResolutionTimeMinutes() != null) {
            validateMinutes(request.getResolutionTimeMinutes(), "resolutionTimeMinutes");
            rule.setResolutionTimeMinutes(request.getResolutionTimeMinutes());
        }
        return rulesRepository.save(rule);
    }

    // -------------------------------------------------------------------- helpers

    private String normalizeLevel(String level) {
        String l = level == null ? null : level.trim().toUpperCase();
        if (l == null || !PRIORITIES.contains(l)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "level must be LOW, MEDIUM, HIGH or URGENT");
        }
        return l;
    }

    private void validateMinutes(Integer minutes, String name) {
        if (minutes != null && minutes <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " must be greater than zero");
        }
    }

    private Users loadActor(Long actorId) {
        if (actorId == null) {
            return null;
        }
        return userRepository.findById(actorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}