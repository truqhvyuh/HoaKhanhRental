package com.hoakhanh.rental.controller.listing;

import com.hoakhanh.rental.model.dto.listing.EngagementDtos;
import com.hoakhanh.rental.service.listing.ContactRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ContactRequestController {

    private final ContactRequestService service;

    public ContactRequestController(ContactRequestService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/rooms/{roomId}/contact-requests")
    public ResponseEntity<EngagementDtos.ContactItem> create(
            @PathVariable Long roomId,
            @Valid @RequestBody EngagementDtos.ContactCreateRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(roomId, request, jwt));
    }

    @GetMapping("/api/v1/contact-requests/mine")
    public List<EngagementDtos.ContactItem> sentByMe(
            @AuthenticationPrincipal Jwt jwt) {
        return service.sentByMe(jwt);
    }

    @GetMapping("/api/v1/landlord/contact-requests")
    public List<EngagementDtos.ContactItem> receivedByLandlord(
            @AuthenticationPrincipal Jwt jwt) {
        return service.receivedByLandlord(jwt);
    }

    @PatchMapping("/api/v1/landlord/contact-requests/{id}")
    public EngagementDtos.ContactItem handle(
            @PathVariable Long id,
            @Valid @RequestBody EngagementDtos.ContactHandleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.handle(id, request, jwt);
    }

    @PatchMapping("/api/v1/contact-requests/{id}/reschedule")
    public EngagementDtos.ContactItem reschedule(
            @PathVariable Long id,
            @Valid @RequestBody EngagementDtos.ContactRescheduleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.rescheduleByStudent(id, request, jwt);
    }

    @PatchMapping("/api/v1/contact-requests/{id}/cancel")
    public EngagementDtos.ContactItem cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return service.cancelByStudent(id, jwt);
    }

    @PatchMapping("/api/v1/contact-requests/{id}/accept")
    public EngagementDtos.ContactItem accept(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return service.acceptByStudent(id, jwt);
    }
}
