package com.hoakhanh.rental.controller.listing;

import com.hoakhanh.rental.model.dto.listing.EngagementDtos;
import com.hoakhanh.rental.service.listing.FavoriteRoomService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class FavoriteRoomController {

    private final FavoriteRoomService service;

    public FavoriteRoomController(FavoriteRoomService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/favorites")
    public List<EngagementDtos.FavoriteItem> myFavorites(
            @AuthenticationPrincipal Jwt jwt) {
        return service.myFavorites(jwt);
    }

    @GetMapping("/api/v1/favorites/room-ids")
    public List<Long> myFavoriteRoomIds(@AuthenticationPrincipal Jwt jwt) {
        return service.myFavoriteRoomIds(jwt);
    }

    @PostMapping("/api/v1/favorites/{roomId}")
    public ResponseEntity<EngagementDtos.FavoriteState> add(
            @PathVariable Long roomId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.add(roomId, jwt));
    }

    @DeleteMapping("/api/v1/favorites/{roomId}")
    public EngagementDtos.FavoriteState remove(
            @PathVariable Long roomId, @AuthenticationPrincipal Jwt jwt) {
        return service.remove(roomId, jwt);
    }
}
