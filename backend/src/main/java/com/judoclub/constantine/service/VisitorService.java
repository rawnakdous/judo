package com.judoclub.constantine.service;

import com.judoclub.constantine.dto.VisitorDtos.VisitorStats;
import com.judoclub.constantine.security.NewVisitorLimiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Counts anonymous visitors: total, regular (2+ different days) and online now. */
@Service
public class VisitorService {
    private final JdbcTemplate jdbc;
    private final NewVisitorLimiter newVisitorLimiter;
    private final Duration onlineWindow;
    private final Clock clock;

    @Autowired
    public VisitorService(JdbcTemplate jdbc, NewVisitorLimiter newVisitorLimiter,
                          @Value("${app.visitors.online-window:5m}") Duration onlineWindow) {
        this(jdbc, newVisitorLimiter, onlineWindow, Clock.systemUTC());
    }

    VisitorService(JdbcTemplate jdbc, NewVisitorLimiter newVisitorLimiter, Duration onlineWindow, Clock clock) {
        this.jdbc = jdbc;
        this.newVisitorLimiter = newVisitorLimiter;
        this.onlineWindow = onlineWindow;
        this.clock = clock;
    }

    /** Records that this browser has the site open now. Unknown IDs over the per-IP cap are ignored. */
    @Transactional
    public void heartbeat(UUID visitorId, String ip) {
        Instant now = clock.instant();
        Boolean known = jdbc.queryForObject("select exists(select 1 from visitors where id = ?)", Boolean.class, visitorId);
        if (!Boolean.TRUE.equals(known) && !newVisitorLimiter.tryAcquire(ip)) {
            return;
        }
        Timestamp at = Timestamp.from(now);
        jdbc.update("""
                insert into visitors (id, first_seen_at, last_seen_at) values (?, ?, ?)
                on conflict (id) do update set last_seen_at = greatest(visitors.last_seen_at, excluded.last_seen_at)
                """, visitorId, at, at);
        LocalDate day = now.atZone(EventService.CLUB_ZONE).toLocalDate();
        jdbc.update("insert into visitor_days (visitor_id, day) values (?, ?) on conflict do nothing", visitorId, day);
    }

    @Transactional(readOnly = true)
    public VisitorStats stats() {
        Instant now = clock.instant();
        long total = count("select count(*) from visitors");
        long regular = count("""
                select count(*) from (
                    select visitor_id from visitor_days group by visitor_id having count(*) >= 2
                ) regulars
                """);
        long onlineNow = count("select count(*) from visitors where last_seen_at > ?", Timestamp.from(now.minus(onlineWindow)));
        return new VisitorStats(total, regular, onlineNow, (int) onlineWindow.toMinutes(), now);
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }
}
