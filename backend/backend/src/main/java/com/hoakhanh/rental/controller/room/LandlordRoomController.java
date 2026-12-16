
package com.hoakhanh.rental.controller.room;

import com.hoakhanh.rental.model.dto.room.CreateRoomRequest;
import com.hoakhanh.rental.model.dto.room.LandlordRoomResponse;
import com.hoakhanh.rental.model.dto.room.UpdateRoomRequest;
import com.hoakhanh.rental.model.dto.room.UpdateRoomStatusRequest;
import com.hoakhanh.rental.service.room.LandlordRoomService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.HttpStatus;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/landlord/rooms")
public class LandlordRoomController {

    private final LandlordRoomService landlordRoomService;

    public LandlordRoomController(
            LandlordRoomService landlordRoomService
    ) {
        this.landlordRoomService = landlordRoomService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createRoom(
            @Valid @RequestBody CreateRoomRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long roomId = landlordRoomService.createRoom(
                request,
                jwt
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", roomId,
                        "message",
                        "Room created successfully",
                        "moderationStatus", "PENDING"
                ));
    }

    @PutMapping("/{roomId}")
    public LandlordRoomResponse updateMyRoom(
            @PathVariable Long roomId,
            @Valid @RequestBody UpdateRoomRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return landlordRoomService.updateMyRoom(
                roomId, request, jwt
        );
    }


    @GetMapping("/{roomId}")
    public LandlordRoomResponse getMyRoomById(
            @PathVariable Long roomId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return landlordRoomService.getMyRoomById(roomId, jwt);
    }


    @GetMapping
    public List<LandlordRoomResponse> getMyRooms(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return landlordRoomService.getMyRooms(jwt);
    }

    @PatchMapping("/{roomId}/status")
    public LandlordRoomResponse updateRoomStatus(
            @PathVariable Long roomId,
            @Valid @RequestBody UpdateRoomStatusRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return landlordRoomService.updateRoomStatus(
                roomId, request, jwt
        );
    }

    @DeleteMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyRoom(
            @PathVariable Long roomId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        landlordRoomService.deleteMyRoom(roomId, jwt);
    }


}
