package com.pawcare.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * NFR-005: 5 failed logins within 15 minutes block the account for 15 minutes.
 * Kept in memory, so it resets on restart and assumes a single server.
 */
@Component
public class LoginThrottle {

    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private static final class Entry {
        private final Deque<Instant> failures = new ArrayDeque<>();
        private Instant blockedUntil = Instant.MIN;
    }

    private final Map<String, Entry> entries = new HashMap<>();
    private final Clock clock = Clock.systemUTC();

    public synchronized boolean isBlocked(String email) {
        Entry e = entries.get(email);
        return e != null && clock.instant().isBefore(e.blockedUntil);
    }

    public synchronized void recordFailure(String email) {
        Instant now = clock.instant();
        Entry e = entries.computeIfAbsent(email, key -> new Entry());
        e.failures.removeIf(time -> time.isBefore(now.minus(WINDOW)));
        e.failures.add(now);
        if (e.failures.size() >= MAX_FAILURES) {
            e.blockedUntil = now.plus(WINDOW);
            e.failures.clear();
        }
    }

    public synchronized void reset(String email) {
        entries.remove(email);
    }
}
