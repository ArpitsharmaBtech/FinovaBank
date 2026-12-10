package com.finova.config;

import com.finova.service.EmailService;
import com.finova.service.impl.LogEmailService;
import com.finova.service.impl.SmtpEmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/**
 * Always provides exactly one EmailService bean (so the app can never fail to start because of a
 * mistyped provider value). Real SMTP is used when finova.mail.provider starts with "smtp".
 */
@Configuration
public class EmailConfig {

    @Bean
    EmailService emailService(FinovaProperties props, JavaMailSender sender,
                              @Value("${spring.mail.username:}") String username) {
        if (!props.getMail().isSmtp()) return new LogEmailService();
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Real email is enabled but spring.mail.username (MAIL_USERNAME) is empty");
        }
        if (sender instanceof JavaMailSenderImpl impl) {
            impl.setUsername(username.trim());
            if (impl.getPassword() != null) impl.setPassword(impl.getPassword().replaceAll("\\s", "")); // Google shows app passwords with spaces
        }
        String from = props.getMail().getFrom();
        return new SmtpEmailService(sender, from == null || from.isBlank() ? username.trim() : from.trim());
    }
}
