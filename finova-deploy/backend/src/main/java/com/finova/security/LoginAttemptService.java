package com.finova.security;

import com.finova.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory brute-force protection: 5 failures lock the identifier for 15 minutes. */
@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);

    private record State(int fails, Instant lockedUntil) {}

    private final Map<String, State> states = new ConcurrentHashMap<>();

    public void checkAllowed(String id) {
        State s = states.get(id);
        if (s != null && s.lockedUntil() != null && s.lockedUntil().isAfter(Instant.now())) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed login attempts. Please try again after 15 minutes.");
        }
    }

    public void failed(String id) {
        states.merge(id, new State(1, null), (old, ignored) -> {
            int f = (old.lockedUntil() != null && old.lockedUntil().isBefore(Instant.now()) ? 0 : old.fails()) + 1;
            return f >= MAX_FAILURES ? new State(0, Instant.now().plus(LOCK)) : new State(f, null);
        });
    }

    public void succeeded(String id) { states.remove(id); }
}
