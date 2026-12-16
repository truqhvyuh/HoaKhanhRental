package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
