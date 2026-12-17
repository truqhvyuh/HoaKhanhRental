
package com.hoakhanh.rental.model.dto.room;

import com.hoakhanh.rental.model.entity.room.Room;
import java.math.BigDecimal;

public record LandlordRoomResponse(
        Long id,
        String title,
        String description,
        String address,
        String areaName,
        BigDecimal price,
        BigDecimal areaSqm,
        Integer maxOccupants,
        String moderationStatus,
        String occupancyStatus,
        String visibilityStatus,
        Long rentalAreaId,
        String roomNumber,
        java.time.OffsetDateTime listingExpiresAt,
        String removalReason
) {
    public static LandlordRoomResponse from(Room room) {
        return new LandlordRoomResponse(
                room.getId(),
                room.getTitle(),
                room.getDescription(),
                room.getAddress(),
                room.getAreaName(),
                room.getPrice(),
                room.getAreaSqm(),
                room.getMaxOccupants(),
                room.getModerationStatus().name(),
                room.getOccupancyStatus().name(),
                room.getVisibilityStatus().name(),
                room.getRentalAreaId(), room.getRoomNumber(),
                room.getListingExpiresAt(), room.getRemovalReason()
        );
    }
}
