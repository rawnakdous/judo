package com.judoclub.constantine;

import com.judoclub.constantine.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VisitorStatsIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private void heartbeat(UUID id) throws Exception {
        mockMvc.perform(post("/api/visits/heartbeat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("visitorId", id.toString()))))
                .andExpect(status().isNoContent());
    }

    @Test
    void anonymousHeartbeatsAreCountedOncePerBrowser() throws Exception {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        heartbeat(a);
        heartbeat(a);
        heartbeat(b);

        mockMvc.perform(get("/api/admin/stats/visitors").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.regular").value(0)) // same day twice is not "regular"
                .andExpect(jsonPath("$.onlineNow").value(2))
                .andExpect(jsonPath("$.onlineWindowMinutes").value(5))
                .andExpect(jsonPath("$.generatedAt").exists());
    }

    @Test
    void visitorSeenOnTwoDifferentDaysIsRegular() throws Exception {
        UUID returning = UUID.randomUUID();
        UUID once = UUID.randomUUID();
        heartbeat(returning);
        heartbeat(once);
        jdbc.update("insert into visitor_days (visitor_id, day) values (?, current_date - 3)", returning);

        mockMvc.perform(get("/api/admin/stats/visitors").cookie(adminCookie()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.regular").value(1));
    }

    @Test
    void visitorsQuietForMoreThanFiveMinutesAreNotOnline() throws Exception {
        UUID gone = UUID.randomUUID();
        UUID here = UUID.randomUUID();
        heartbeat(gone);
        heartbeat(here);
        jdbc.update("update visitors set last_seen_at = now() - interval '6 minutes' where id = ?", gone);

        mockMvc.perform(get("/api/admin/stats/visitors").cookie(adminCookie()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.onlineNow").value(1));
    }

    @Test
    void invalidOrMissingVisitorIdIsRejected() throws Exception {
        mockMvc.perform(post("/api/visits/heartbeat").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("visitorId", "not-a-uuid"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/visits/heartbeat").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statsAreAdminOnly() throws Exception {
        mockMvc.perform(get("/api/admin/stats/visitors")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/stats/visitors").cookie(userCookie())).andExpect(status().isForbidden());
    }
}
