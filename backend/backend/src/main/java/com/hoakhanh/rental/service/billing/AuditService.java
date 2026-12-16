package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.entity.billing.AuditLog;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.repository.billing.AuditLogRepository;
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
