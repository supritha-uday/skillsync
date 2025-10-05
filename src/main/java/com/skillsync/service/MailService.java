package com.skillsync.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Replace with JavaMailSender or SES/SendGrid in production.
 * This stub only logs mail send events.
 */
@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    public void sendHtml(String to, String subject, String htmlBody) {
        // Do NOT log full HTML in prod. This is for dev only.
        log.info("MAIL stub -> to={} subject={}", to, subject);
        log.debug("MAIL stub body: {}", htmlBody);
    }
}
