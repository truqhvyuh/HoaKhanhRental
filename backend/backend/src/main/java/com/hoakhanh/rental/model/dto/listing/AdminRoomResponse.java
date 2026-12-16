
package com.hoakhanh.rental.model.dto.listing;

import com.hoakhanh.rental.model.entity.room.Room;
import java.math.BigDecimal;

public record AdminRoomResponse(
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
        Long landlordId
) {
    public static AdminRoomResponse from(Room room) {
        return new AdminRoomResponse(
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
                room.getLandlord().getId()
        );
    }
}
