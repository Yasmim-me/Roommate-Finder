package com.roommatefinder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuditService {
    private static final Logger AUDIT = LoggerFactory.getLogger("SECURITY_AUDIT");

    public void authentication(String email, boolean success, String detail) {
        AUDIT.info("timestamp={} event=AUTH email={} success={} detail={}", Instant.now(), email, success, detail);
    }

    public void matchTransition(String matchId, String actorId, String status) {
        AUDIT.info("timestamp={} event=MATCH_TRANSITION matchId={} actorId={} status={}",
                Instant.now(), matchId, actorId, status);
    }

    public void safetyReport(String reportId, String reporterId, String targetId) {
        AUDIT.warn("timestamp={} event=SAFETY_REPORT reportId={} reporterId={} targetId={}",
                Instant.now(), reportId, reporterId, targetId);
    }
}
