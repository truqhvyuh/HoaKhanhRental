package com.hoakhanh.rental.model.dto.listing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public final class ReportDtos {
    private ReportDtos() {}

    public record CreateRequest(
            @NotBlank @Size(max = 100) String reason,
            String detail
    ) {}

    public record ResolveRequest(
            @NotBlank String action,
            String resolutionNote
    ) {}

    public record Item(
            Long id, Long roomId, String roomTitle, Long reporterId,
            String reporterName, String reason, String detail,
            String status, String resolutionNote,
            OffsetDateTime resolvedAt, OffsetDateTime createdAt,
            long pendingReportCount
    ) {}
}
