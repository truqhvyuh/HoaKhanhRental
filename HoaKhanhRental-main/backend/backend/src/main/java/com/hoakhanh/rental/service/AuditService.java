package com.hoakhanh.rental.service;

import com.hoakhanh.rental.entity.AuditLog;
import com.hoakhanh.rental.entity.User;
import com.hoakhanh.rental.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

/** ENT-22: ghi lich su thao tac nhay cam (chi them, khong sua/xoa). */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void log(User user, String action, String entityType,
                    Long entityId, String detail) {
        AuditLog log = new AuditLog();
        log.setUser(user);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(detail);
        repository.save(log);
    }
}
