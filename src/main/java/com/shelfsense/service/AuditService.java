package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.AuditLog;
import com.shelfsense.repository.AuditLogRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class AuditService {
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public AuditService(AuditLogRepository auditLog, Clock clock) {
        this.auditLog = auditLog;
        this.clock = clock;
    }

    public void log(String email, String action, String entity, Long id, String details) {
        auditLog.save(new AuditLog(email, action, entity, id, details, clock.instant()));
    }
}
