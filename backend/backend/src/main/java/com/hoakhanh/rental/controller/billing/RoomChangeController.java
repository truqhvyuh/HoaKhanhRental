package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.service.billing.RoomChangeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class RoomChangeController {
    private final RoomChangeService roomChanges;

    public RoomChangeController(RoomChangeService roomChanges) {
        this.roomChanges = roomChanges;
    }

    @GetMapping("/room-changes/mine")
    public List<RoomChangeItem> mine(@AuthenticationPrincipal Jwt jwt) {
        return roomChanges.mine(jwt);
    }

    @GetMapping("/tenancies/{tenancyId}/room-change-options")
    public List<RoomOption> options(@PathVariable Long tenancyId,
                                    @AuthenticationPrincipal Jwt jwt) {
        return roomChanges.availableRooms(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/room-changes")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomChangeItem create(@PathVariable Long tenancyId,
                                 @Valid @RequestBody CreateRoomChangeRequest body,
                                 @AuthenticationPrincipal Jwt jwt) {
        return roomChanges.create(tenancyId, body, jwt);
    }

    @PatchMapping("/room-changes/{requestId}")
    public RoomChangeItem decide(@PathVariable Long requestId,
                                 @Valid @RequestBody RoomChangeDecision body,
                                 @AuthenticationPrincipal Jwt jwt) {
        return roomChanges.decide(requestId, body, jwt);
    }
}
