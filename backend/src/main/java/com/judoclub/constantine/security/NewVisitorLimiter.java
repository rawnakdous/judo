package com.judoclub.constantine.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caps how many <em>new</em> visitor IDs one IP can register per window, so a script cannot inflate
 * the visitor count with random IDs. The cap is high on purpose: a whole venue can share one Wi-Fi IP.
 * Heartbeats from already-known visitors are never limited.
 */
@Component
public class NewVisitorLimiter {
    private static final int MAX_TRACKED_IPS = 10_000;

    private final int maxNewPerIp;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> newByIp = new ConcurrentHashMap<>();

    @Autowired
    public NewVisitorLimiter(@Value("${app.visitors.max-new-per-ip:300}") int maxNewPerIp,
                             @Value("${app.visitors.new-window:1h}") Duration window) {
        this(maxNewPerIp, window, Clock.systemUTC());
    }

    NewVisitorLimiter(int maxNewPerIp, Duration window, Clock clock) {
        this.maxNewPerIp = maxNewPerIp;
        this.window = window;
        this.clock = clock;
    }

    /** @return true (and counts it) if this IP may register one more new visitor now. */
    public boolean tryAcquire(String ip) {
        Instant now = clock.instant();
        Deque<Instant> events = newByIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (events) {
            prune(events, now);
            allowed = events.size() < maxNewPerIp;
            if (allowed) events.addLast(now);
        }
        if (newByIp.size() > MAX_TRACKED_IPS) {
            newByIp.entrySet().removeIf(entry -> {
                synchronized (entry.getValue()) {
                    prune(entry.getValue(), now);
                    return entry.getValue().isEmpty();
                }
            });
        }
        return allowed;
    }

    /** Clears all counters (tests). */
    public void reset() {
        newByIp.clear();
    }

    private void prune(Deque<Instant> events, Instant now) {
        Instant cutoff = now.minus(window);
        while (!events.isEmpty() && !events.peekFirst().isAfter(cutoff)) {
            events.pollFirst();
        }
    }
}
