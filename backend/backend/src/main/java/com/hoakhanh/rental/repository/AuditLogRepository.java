package com.hoakhanh.rental.repository;

import com.hoakhanh.rental.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
