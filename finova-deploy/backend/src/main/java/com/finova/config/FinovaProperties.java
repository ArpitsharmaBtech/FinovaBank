package com.finova.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter @Setter
@ConfigurationProperties(prefix = "finova")
public class FinovaProperties {
    private Jwt jwt = new Jwt();
    private Otp otp = new Otp();
    private Mail mail = new Mail();
    private Cors cors = new Cors();
    private Manager manager = new Manager();
    private Seed seed = new Seed();

    @Getter @Setter public static class Jwt { private String secret = ""; private long expirationMinutes = 60; }
    @Getter @Setter public static class Otp {
        private int expiryMinutes = 5; private int maxAttempts = 5; private int resendCooldownSeconds = 30;
        private boolean exposeInResponse = false; private String secret = "";
    }
    @Getter @Setter public static class Mail {
        private String provider = "smtp"; private String from = "";
        /** Tolerant check: anything starting with "smtp" (trimmed, any case) means real email. */
        public boolean isSmtp() { return provider != null && provider.trim().toLowerCase().startsWith("smtp"); }
    }
    @Getter @Setter public static class Cors { private String allowedOrigins = "http://localhost:5173"; }
    @Getter @Setter public static class Manager {
        private String email = ""; private String password = ""; private String name = "Bank Manager";
    }
    @Getter @Setter public static class Seed { private boolean enabled = false; }
}
