package com.hoakhanh.rental.controller.room;

import com.hoakhanh.rental.model.dto.room.AmenityDtos;
import com.hoakhanh.rental.service.room.AmenityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AmenityController {

    private final AmenityService service;

    public AmenityController(AmenityService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/amenities")
    public List<AmenityDtos.Item> catalog() {
        return service.catalog(true);
    }

    @GetMapping("/api/v1/admin/amenities")
    public List<AmenityDtos.Item> adminCatalog(@AuthenticationPrincipal Jwt jwt) {
        return service.adminCatalog(jwt);
    }

    @PostMapping("/api/v1/admin/amenities")
    public ResponseEntity<AmenityDtos.Item> create(
            @Valid @RequestBody AmenityDtos.SaveRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request, jwt));
    }

    @PutMapping("/api/v1/admin/amenities/{id}")
    public AmenityDtos.Item update(@PathVariable Long id,
                                   @Valid @RequestBody AmenityDtos.SaveRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, request, jwt);
    }

    @PatchMapping("/api/v1/admin/amenities/{id}/activate")
    public AmenityDtos.Item activate(@PathVariable Long id,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(id, true, jwt);
    }

    @PatchMapping("/api/v1/admin/amenities/{id}/deactivate")
    public AmenityDtos.Item deactivate(@PathVariable Long id,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(id, false, jwt);
    }

    @DeleteMapping("/api/v1/admin/amenities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, jwt);
    }

    @GetMapping("/api/v1/rooms/{roomId}/amenities")
    public List<AmenityDtos.Item> roomAmenities(@PathVariable Long roomId) {
        return service.roomAmenities(roomId);
    }

    @PutMapping("/api/v1/landlord/rooms/{roomId}/amenities")
    public List<AmenityDtos.Item> assign(
            @PathVariable Long roomId,
            @Valid @RequestBody AmenityDtos.AssignRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.assign(roomId, request, jwt);
    }
}
