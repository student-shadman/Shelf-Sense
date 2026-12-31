package com.shelfsense.repository;

import com.shelfsense.entity.AuditLog;

import java.util.List;

public interface AuditLogRepository
        extends org.springframework.data.repository.Repository<AuditLog, Long> {
    AuditLog save(AuditLog entry);

    List<AuditLog> findAll();

    List<AuditLog> findTop300ByOrderByIdDesc();
}
