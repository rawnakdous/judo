package com.judoclub.constantine.controller;

import com.judoclub.constantine.dto.VisitorDtos.HeartbeatRequest;
import com.judoclub.constantine.dto.VisitorDtos.VisitorStats;
import com.judoclub.constantine.service.VisitorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class VisitorController {
    private final VisitorService visitorService;

    /** Public: called by every browser while the site is open. getRemoteAddr() is the real client IP behind Caddy. */
    @PostMapping("/api/visits/heartbeat")
    public ResponseEntity<Void> heartbeat(@Valid @RequestBody HeartbeatRequest request, HttpServletRequest httpRequest) {
        visitorService.heartbeat(request.visitorId(), httpRequest.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/stats/visitors")
    public ResponseEntity<VisitorStats> stats() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(visitorService.stats());
    }
}
