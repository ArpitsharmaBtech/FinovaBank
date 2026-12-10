package com.finova.service;

import com.finova.entity.AuditLog;
import com.finova.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repo;

    public void log(Long performedBy, String action, String entityType, Object entityId, String details) {
        repo.save(AuditLog.builder().performedBy(performedBy).action(action).entityType(entityType)
                .entityId(entityId == null ? null : String.valueOf(entityId)).details(details).build());
    }
}
