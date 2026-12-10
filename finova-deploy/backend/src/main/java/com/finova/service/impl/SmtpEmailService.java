package com.finova.service.impl;

import com.finova.service.EmailService;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/** Real email via SMTP (Gmail, Outlook, SendGrid SMTP, etc). Created by EmailConfig. */
public class SmtpEmailService implements EmailService {
    private final JavaMailSender sender;
    private final String from;

    public SmtpEmailService(JavaMailSender sender, String from) {
        this.sender = sender;
        this.from = from;
        org.slf4j.LoggerFactory.getLogger(SmtpEmailService.class)
                .info("=== EMAIL MODE: REAL (SMTP). Emails will be sent from {} ===", from);
    }

    @Override
    public void send(String toEmail, String subject, String body) {
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(toEmail);
        m.setSubject(subject);
        m.setText(body);
        sender.send(m);
    }
}
