package com.judoclub.constantine.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class VisitorDtos {
    private VisitorDtos() {}

    /** Sent by every browser about once a minute while the site is open and visible. */
    public record HeartbeatRequest(@NotNull(message = "Identifiant visiteur requis") UUID visitorId) {}

    /**
     * @param total    browsers that ever opened the site
     * @param regular  browsers seen on at least 2 different days
     * @param onlineNow browsers seen during the last {@code onlineWindowMinutes} minutes
     */
    public record VisitorStats(long total, long regular, long onlineNow, int onlineWindowMinutes, Instant generatedAt) {}
}
