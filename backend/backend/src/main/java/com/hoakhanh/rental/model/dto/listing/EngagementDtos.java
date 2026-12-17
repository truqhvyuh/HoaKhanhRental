package com.hoakhanh.rental.model.dto.listing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class EngagementDtos {
    private EngagementDtos() {}

    public record FavoriteItem(
            Long roomId, String title, String address, String areaName,
            BigDecimal price, BigDecimal areaSqm, Integer maxOccupants,
            String moderationStatus, String occupancyStatus,
            String visibilityStatus, String photoUrl,
            OffsetDateTime savedAt
    ) {}

    public record FavoriteState(Long roomId, boolean favorite) {}

    public record ContactCreateRequest(
            @NotBlank @Size(max = 1000) String message,
            OffsetDateTime preferredTime
    ) {}

    public record ContactHandleRequest(
            @NotBlank String status,
            OffsetDateTime preferredTime
    ) {}

    public record ContactRescheduleRequest(
            OffsetDateTime preferredTime
    ) {}

    public record ContactItem(
            Long id, Long roomId, String roomTitle,
            Long senderId, String senderName, String senderEmail,
            Long landlordId, String landlordName,
            String message, OffsetDateTime preferredTime,
            String status, OffsetDateTime handledAt,
            OffsetDateTime createdAt
    ) {}
}
