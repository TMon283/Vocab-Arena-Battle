package com.vocabarena.identity;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Counts recent failures per key (e.g. a login name) and blocks the key after {@code max} failures inside the window
 * (NFR-SEC-002). The number of tracked keys is capped so random-name spraying cannot exhaust memory.
 * shortcut: in-memory, one backend instance; move to Redis when running more than one instance.
 */
public final class AttemptLimiter {

    private static final int MAX_KEYS = 100_000;

    private final int max;
    private final Duration window;
    private final Map<String, Deque<Instant>> failures = new HashMap<>();

    public AttemptLimiter(int max, Duration window) {
        this.max = max;
        this.window = window;
    }

    public synchronized boolean isBlocked(String key, Instant now) {
        Deque<Instant> recent = failures.get(key);
        if (recent == null) {
            return false;
        }
        prune(recent, now);
        if (recent.isEmpty()) {
            failures.remove(key);
        }
        return recent.size() >= max;
    }

    public synchronized void recordFailure(String key, Instant now) {
        if (failures.size() >= MAX_KEYS && !failures.containsKey(key)) {
            failures.values().forEach(d -> prune(d, now));
            failures.values().removeIf(Deque::isEmpty);
            if (failures.size() >= MAX_KEYS) {
                failures.clear(); // fail open rather than grow without bound
            }
        }
        failures.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(now);
    }

    public synchronized void recordSuccess(String key) {
        failures.remove(key);
    }

    private void prune(Deque<Instant> recent, Instant now) {
        while (!recent.isEmpty() && !recent.peekFirst().plus(window).isAfter(now)) {
            recent.removeFirst();
        }
    }
}
