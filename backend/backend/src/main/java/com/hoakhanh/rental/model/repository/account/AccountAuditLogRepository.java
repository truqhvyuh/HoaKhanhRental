package com.hoakhanh.rental.model.repository.account;

import com.hoakhanh.rental.model.entity.account.AccountAuditLog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AccountAuditLogRepository extends JpaRepository<AccountAuditLog, Long> {

    List<AccountAuditLog> findByTargetUser_IdOrderByCreatedAtDesc(Long targetUserId);
    List<AccountAuditLog> findTop50ByOrderByCreatedAtDesc();

}
