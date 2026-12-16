package com.hoakhanh.rental.model.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public final class AdminUserDtos {
    private AdminUserDtos() {}

    public record Item(
            Long id, String fullName, String email, String phone,
            String role, boolean active, OffsetDateTime createdAt
    ) {}

    public record ResetPasswordRequest(
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record AuditItem(
            Long id, Long actorId, String actorName, Long targetUserId,
            String targetName, String action, String detail,
            OffsetDateTime createdAt
    ) {}
}
