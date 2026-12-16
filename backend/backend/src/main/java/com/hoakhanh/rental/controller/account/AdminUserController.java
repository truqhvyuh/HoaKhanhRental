package com.hoakhanh.rental.controller.account;

import com.hoakhanh.rental.model.dto.account.AdminUserDtos;
import com.hoakhanh.rental.service.account.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminUserDtos.Item> search(
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal Jwt jwt) {
        return service.search(keyword, jwt);
    }

    @PatchMapping("/{id}/lock")
    public AdminUserDtos.Item lock(@PathVariable Long id,
                                   @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(id, false, jwt);
    }

    @PatchMapping("/{id}/unlock")
    public AdminUserDtos.Item unlock(@PathVariable Long id,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(id, true, jwt);
    }

    @PatchMapping("/{id}/reset-password")
    public AdminUserDtos.Item resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserDtos.ResetPasswordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.resetPassword(id, request, jwt);
    }

    @GetMapping("/audit-logs")
    public List<AdminUserDtos.AuditItem> auditLogs(
            @RequestParam(required = false) Long targetUserId,
            @AuthenticationPrincipal Jwt jwt) {
        return service.auditLogs(targetUserId, jwt);
    }
}
