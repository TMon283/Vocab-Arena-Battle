package com.vocabarena.identity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AttemptLimiterTest {

    static final Instant T0 = Instant.parse("2026-12-06T12:00:00Z");

    @Test
    void blocksAKeyAfterTooManyFailuresInsideTheWindow() {
        AttemptLimiter limiter = new AttemptLimiter(3, Duration.ofMinutes(15));
        for (int i = 0; i < 3; i++) {
            assertFalse(limiter.isBlocked("minh", T0));
            limiter.recordFailure("minh", T0);
        }

        assertTrue(limiter.isBlocked("minh", T0.plusSeconds(60)));
        assertFalse(limiter.isBlocked("other", T0.plusSeconds(60)), "keys are independent");
    }

    @Test
    void unblocksWhenTheWindowHasPassed() {
        AttemptLimiter limiter = new AttemptLimiter(3, Duration.ofMinutes(15));
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("minh", T0);
        }

        assertFalse(limiter.isBlocked("minh", T0.plus(Duration.ofMinutes(16))));
    }

    @Test
    void successClearsThePreviousFailures() {
        AttemptLimiter limiter = new AttemptLimiter(3, Duration.ofMinutes(15));
        limiter.recordFailure("minh", T0);
        limiter.recordFailure("minh", T0);

        limiter.recordSuccess("minh");
        limiter.recordFailure("minh", T0);

        assertFalse(limiter.isBlocked("minh", T0));
    }
}
