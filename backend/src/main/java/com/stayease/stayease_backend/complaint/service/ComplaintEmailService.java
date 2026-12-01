package com.stayease.stayease_backend.complaint.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.stayease.stayease_backend.User.Entity.Users;

/**
 * Central place for complaint emails.
 *
 * The shared pom.xml has no spring-boot-starter-mail yet, and the guide says to agree
 * pom.xml / mail config with the integration lead first. So this class only LOGS for now.
 * When mail is approved: add spring-boot-starter-mail, set the SMTP settings through
 * environment variables, set stayease.complaint.email-enabled=true and put the
 * JavaMailSender code where the TODO is.
 */
@Service
public class ComplaintEmailService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintEmailService.class);

    @Value("${stayease.complaint.email-enabled:false}")
    private boolean emailEnabled;

    public void sendEmail(Users to, String subject, String body) {
        if (to == null || to.getEmail() == null || to.getEmail().isBlank()) {
            return;
        }
        try {
            if (!emailEnabled) {
                // log the user id only, never the address or the message text
                log.info("Email disabled. Would send '{}' to user id {}", subject, to.getId());
                return;
            }
            // TODO (after mail dependency is approved):
            // SimpleMailMessage m = new SimpleMailMessage();
            // m.setTo(to.getEmail()); m.setSubject(subject); m.setText(body);
            // mailSender.send(m);
            log.info("Email sent to user id {}", to.getId());
        } catch (Exception e) {
            log.warn("Email failed for user id {}: {}", to.getId(), e.getClass().getSimpleName());
        }
    }
}