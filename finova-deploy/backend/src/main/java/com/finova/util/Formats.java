package com.finova.util;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class Formats {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private Formats() {}

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "****";
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String shown = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return shown + "****" + email.substring(at);
    }

    public static String maskAccount(String acc) {
        if (acc == null || acc.length() < 4) return "****";
        return "XXXXXXXX" + acc.substring(acc.length() - 4);
    }

    public static String money(BigDecimal amount) {
        return "INR " + String.format("%,.2f", amount);
    }

    public static String newReference() {
        StringBuilder sb = new StringBuilder("FNV").append(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        for (int i = 0; i < 10; i++) sb.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        return sb.toString();
    }

    public static String newAccountNumber() {
        long n = 100_000_000_000L + (long) (RANDOM.nextDouble() * 900_000_000_000L);
        return String.valueOf(n);
    }
}
