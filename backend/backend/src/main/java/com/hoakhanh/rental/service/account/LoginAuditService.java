package com.hoakhanh.rental.service.account;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class LoginAuditService {
    private final JdbcTemplate jdbc;
    public LoginAuditService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String email, boolean success, String reason) {
        jdbc.update("INSERT INTO login_logs(user_id,email,success,reason) VALUES (?,?,?,?)",
                userId, email, success, reason);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailure(Long userId) {
        Integer count = jdbc.queryForObject(
                "UPDATE users SET failed_login_count=failed_login_count+1, " +
                "locked_until=CASE WHEN failed_login_count+1>=5 THEN now()+interval '15 minutes' ELSE locked_until END " +
                "WHERE id=? RETURNING failed_login_count", Integer.class, userId);
        return count == null ? 0 : count;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reset(Long userId) {
        jdbc.update("UPDATE users SET failed_login_count=0, locked_until=NULL WHERE id=?", userId);
    }

    public OffsetDateTime lockedUntil(Long userId) {
        Boolean locked = jdbc.queryForObject(
            "SELECT locked_until IS NOT NULL AND locked_until > now() FROM users WHERE id=?",
            Boolean.class, userId);
        return Boolean.TRUE.equals(locked) ? OffsetDateTime.now().plusMinutes(15) : null;
    }
}
