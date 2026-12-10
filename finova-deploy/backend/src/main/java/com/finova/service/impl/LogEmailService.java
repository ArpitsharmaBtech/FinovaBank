package com.finova.service.impl;

import com.finova.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Test-only email provider: prints emails (including OTPs) to the backend console. */
public class LogEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(LogEmailService.class);

    public LogEmailService() {
        log.warn("=== EMAIL MODE: TEST ONLY. Emails are NOT sent, only printed here. ===");
    }

    @Override
    public void send(String toEmail, String subject, String body) {
        log.info("[DEV EMAIL] to={} | subject={} | {}", toEmail, subject, body);
    }
}
