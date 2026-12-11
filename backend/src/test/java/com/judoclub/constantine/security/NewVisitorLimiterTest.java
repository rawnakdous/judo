package com.judoclub.constantine.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class NewVisitorLimiterTest {

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-11T10:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void capsNewVisitorsPerIpAndRecoversAfterTheWindow() {
        MutableClock clock = new MutableClock();
        NewVisitorLimiter limiter = new NewVisitorLimiter(2, Duration.ofHours(1), clock);

        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isFalse();
        assertThat(limiter.tryAcquire("2.2.2.2")).isTrue(); // other IPs unaffected

        clock.now = clock.now.plus(Duration.ofMinutes(61));
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
    }
}
