
package com.hoakhanh.rental.model.dto.room;

import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateRoomStatusRequest(
        @NotNull VisibilityStatus visibilityStatus,
        @NotNull OccupancyStatus occupancyStatus
) {}
