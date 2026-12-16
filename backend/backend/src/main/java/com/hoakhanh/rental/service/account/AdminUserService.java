package com.hoakhanh.rental.service.account;

import com.hoakhanh.rental.model.dto.account.AdminUserDtos;
import com.hoakhanh.rental.model.entity.account.AccountAuditLog;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.repository.account.AccountAuditLogRepository;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final AccountAuditLogRepository auditRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUser;

    public AdminUserService(
            UserRepository userRepository,
            AccountAuditLogRepository auditRepository,
            PasswordEncoder passwordEncoder,
            CurrentUserService currentUser
    ) {
        this.userRepository = userRepository;
        this.auditRepository = auditRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    private AdminUserDtos.Item toItem(User u) {
        return new AdminUserDtos.Item(u.getId(), u.getFullName(), u.getEmail(),
                u.getPhone(), u.getRole().name(), u.isActive(), u.getCreatedAt());
    }

    private void audit(User actor, User target, String action, String detail) {
        AccountAuditLog log = new AccountAuditLog();
        log.setActor(actor);
        log.setTargetUser(target);
        log.setAction(action);
        log.setDetail(detail);
        auditRepository.save(log);
    }

    private User target(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"));
    }

    @Transactional(readOnly = true)
    public List<AdminUserDtos.Item> search(String keyword, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        List<User> users = (keyword == null || keyword.isBlank())
                ? userRepository.findAllByOrderByCreatedAtDesc()
                : userRepository
                    .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByCreatedAtDesc(
                            keyword.trim(), keyword.trim());
        return users.stream().map(this::toItem).toList();
    }

    @Transactional
    public AdminUserDtos.Item setActive(Long id, boolean active, Jwt jwt) {
        User admin = currentUser.requireRole(jwt, Role.ADMIN);
        User user = target(id);
        if (user.getId().equals(admin.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không thể tự khóa tài khoản của chính mình");
        }
        user.setActive(active);
        User saved = userRepository.save(user);
        audit(admin, saved, active ? "UNLOCK" : "LOCK",
                active ? "Mở khóa tài khoản" : "Khóa tài khoản");
        return toItem(saved);
    }

    @Transactional
    public AdminUserDtos.Item resetPassword(
            Long id, AdminUserDtos.ResetPasswordRequest request, Jwt jwt) {
        User admin = currentUser.requireRole(jwt, Role.ADMIN);
        User user = target(id);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        User saved = userRepository.save(user);
        audit(admin, saved, "RESET_PASSWORD", "Đặt lại mật khẩu");
        return toItem(saved);
    }

    @Transactional(readOnly = true)
    public List<AdminUserDtos.AuditItem> auditLogs(Long targetUserId, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        List<AccountAuditLog> logs = targetUserId == null
                ? auditRepository.findTop50ByOrderByCreatedAtDesc()
                : auditRepository.findByTargetUser_IdOrderByCreatedAtDesc(targetUserId);
        return logs.stream().map(l -> new AdminUserDtos.AuditItem(
                l.getId(), l.getActor().getId(), l.getActor().getFullName(),
                l.getTargetUser().getId(), l.getTargetUser().getFullName(),
                l.getAction(), l.getDetail(), l.getCreatedAt())).toList();
    }
}
