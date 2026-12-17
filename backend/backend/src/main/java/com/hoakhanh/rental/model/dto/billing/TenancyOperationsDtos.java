package com.hoakhanh.rental.model.dto.billing;

import com.hoakhanh.rental.model.entity.billing.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class TenancyOperationsDtos {
    private TenancyOperationsDtos() {
    }

    public record RoomOption(Long id, String title, String address) {}

    public record CreateRoomChangeRequest(
            @NotNull Long targetRoomId,
            String reason
    ) {}

    public record RoomChangeDecision(
            @NotNull Boolean approve,
            String note
    ) {}

    public record RoomChangeItem(
            Long id,
            Long tenancyId,
            Long fromRoomId,
            String fromRoomTitle,
            Long targetRoomId,
            String targetRoomTitle,
            BigDecimal previousMonthlyRent,
            BigDecimal newMonthlyRent,
            String requestedBy,
            String reason,
            String status,
            String resolutionNote,
            OffsetDateTime createdAt,
            OffsetDateTime resolvedAt
    ) {
        public static RoomChangeItem from(
                com.hoakhanh.rental.model.entity.billing.RoomChangeRequest request) {
            return new RoomChangeItem(request.getId(),
                    request.getTenancy().getId(),
                    request.getFromRoom().getId(), request.getFromRoom().getTitle(),
                    request.getTargetRoom().getId(), request.getTargetRoom().getTitle(),
                    request.getPreviousMonthlyRent(), request.getNewMonthlyRent(),
                    request.getRequestedBy().getFullName(), request.getReason(),
                    request.getStatus().name(), request.getResolutionNote(),
                    request.getCreatedAt(), request.getResolvedAt());
        }
    }

    public record ResidentRequest(
            @NotBlank String fullName,
            String phone,
            String email,
            String note
    ) {}

    public record ResidentItem(
            Long id,
            Long tenancyId,
            String fullName,
            String phone,
            String email,
            String note,
            boolean active,
            OffsetDateTime createdAt
    ) {
        public static ResidentItem from(TenancyResident resident) {
            return new ResidentItem(resident.getId(), resident.getTenancy().getId(),
                    resident.getFullName(), resident.getPhone(), resident.getEmail(),
                    resident.getNote(), resident.isActive(), resident.getCreatedAt());
        }
    }

    public record MoveOutCreateRequest(
            @NotNull LocalDate requestedDate,
            String note
    ) {}

    public record MoveOutScheduleRequest(
            @NotNull LocalDate scheduledDate,
            String note
    ) {}

    public record AssetRequest(
            @NotBlank String assetName,
            @NotNull AssetCondition condition,
            String note,
            @NotNull @DecimalMin("0") BigDecimal estimatedCharge
    ) {}

    public record AssetItem(
            Long id,
            String assetName,
            String condition,
            String note,
            BigDecimal estimatedCharge,
            String checkedBy,
            OffsetDateTime checkedAt
    ) {
        public static AssetItem from(MoveOutAsset asset) {
            return new AssetItem(asset.getId(), asset.getAssetName(),
                    asset.getCondition().name(), asset.getNote(),
                    asset.getEstimatedCharge(), asset.getCheckedBy().getFullName(),
                    asset.getCheckedAt());
        }
    }

    public record MoveOutItem(
            Long id,
            Long tenancyId,
            LocalDate requestedDate,
            LocalDate scheduledDate,
            String requestedBy,
            String note,
            String status,
            String inspectionNote,
            OffsetDateTime inspectedAt,
            List<AssetItem> assets,
            OffsetDateTime createdAt
    ) {
        public static MoveOutItem from(MoveOutRequest request) {
            return new MoveOutItem(request.getId(), request.getTenancy().getId(),
                    request.getRequestedDate(), request.getScheduledDate(),
                    request.getRequestedBy().getFullName(), request.getNote(),
                    request.getStatus().name(), request.getInspectionNote(),
                    request.getInspectedAt(),
                    request.getAssets().stream().map(AssetItem::from).toList(),
                    request.getCreatedAt());
        }
    }

    public record InspectionCompleteRequest(String note) {}

    public record VehicleCreateRequest(
            @NotBlank String licensePlate,
            @NotBlank String vehicleType,
            String description
    ) {}

    public record VehicleDecisionRequest(
            @NotNull Boolean approve,
            @NotNull @DecimalMin("0") BigDecimal monthlyParkingFee,
            String note
    ) {}

    public record VehicleItem(
            Long id,
            Long tenancyId,
            String licensePlate,
            String vehicleType,
            String description,
            BigDecimal monthlyParkingFee,
            String status,
            String decisionNote,
            String registeredBy,
            OffsetDateTime createdAt
    ) {
        public static VehicleItem from(TenancyVehicle vehicle) {
            return new VehicleItem(vehicle.getId(), vehicle.getTenancy().getId(),
                    vehicle.getLicensePlate(), vehicle.getVehicleType(),
                    vehicle.getDescription(), vehicle.getMonthlyParkingFee(),
                    vehicle.getStatus().name(), vehicle.getDecisionNote(),
                    vehicle.getRegisteredBy().getFullName(), vehicle.getCreatedAt());
        }
    }

    public record TemporaryStayRequest(
            @NotBlank String guestName,
            String guestPhone,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            String purpose
    ) {}

    public record TemporaryStayDecision(
            @NotNull Boolean approve,
            String note
    ) {}

    public record TemporaryStayItem(
            Long id,
            Long tenancyId,
            String guestName,
            String guestPhone,
            LocalDate startDate,
            LocalDate endDate,
            String purpose,
            String status,
            String decisionNote,
            String registeredBy,
            OffsetDateTime createdAt
    ) {
        public static TemporaryStayItem from(TemporaryStay stay) {
            return new TemporaryStayItem(stay.getId(), stay.getTenancy().getId(),
                    stay.getGuestName(), stay.getGuestPhone(), stay.getStartDate(),
                    stay.getEndDate(), stay.getPurpose(), stay.getStatus().name(),
                    stay.getDecisionNote(), stay.getRegisteredBy().getFullName(),
                    stay.getCreatedAt());
        }
    }

    public record IncidentCreateRequest(
            @NotBlank String title,
            @NotBlank String description,
            String priority
    ) {}

    public record IncidentAssignRequest(
            @NotNull Long assigneeId,
            @NotBlank String message
    ) {}

    public record IncidentProgressRequest(
            @NotNull IncidentStatus status,
            @NotBlank String message
    ) {}

    public record IncidentUpdateItem(
            Long id,
            String actorName,
            String previousStatus,
            String status,
            String message,
            OffsetDateTime createdAt
    ) {
        public static IncidentUpdateItem from(IncidentUpdate update) {
            return new IncidentUpdateItem(update.getId(),
                    update.getActor().getFullName(), update.getPreviousStatus(),
                    update.getStatus(), update.getMessage(), update.getCreatedAt());
        }
    }

    public record IncidentItem(
            Long id,
            Long tenancyId,
            String roomTitle,
            String reporterName,
            String title,
            String description,
            String priority,
            String status,
            Long assigneeId,
            String assigneeName,
            OffsetDateTime createdAt,
            List<IncidentUpdateItem> updates
    ) {}
}
