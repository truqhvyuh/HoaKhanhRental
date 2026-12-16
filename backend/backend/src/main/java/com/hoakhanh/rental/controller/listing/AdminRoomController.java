
package com.hoakhanh.rental.controller.listing;

import com.hoakhanh.rental.model.dto.listing.AdminRoomResponse;
import com.hoakhanh.rental.service.listing.AdminRoomService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/rooms")
public class AdminRoomController {

    private final AdminRoomService adminRoomService;

    public AdminRoomController(AdminRoomService adminRoomService) {
        this.adminRoomService = adminRoomService;
    }

    @GetMapping("/pending")
    public List<AdminRoomResponse> getPendingRooms(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return adminRoomService.getPendingRooms(jwt);
    }

    @PatchMapping("/{roomId}/approve")
    public AdminRoomResponse approveRoom(
            @PathVariable Long roomId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return adminRoomService.approveRoom(roomId, jwt);
    }

    @PatchMapping("/{roomId}/reject")
    public AdminRoomResponse rejectRoom(
            @PathVariable Long roomId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return adminRoomService.rejectRoom(roomId, jwt);
    }
}
