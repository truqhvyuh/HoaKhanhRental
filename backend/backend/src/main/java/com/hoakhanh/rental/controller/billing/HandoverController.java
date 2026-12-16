package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.ConfirmRoomReceiptRequest;
import com.hoakhanh.rental.model.dto.billing.BillingDtos.HandoverReadyRequest;
import com.hoakhanh.rental.service.billing.HandoverService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing/tenancies/{tenancyId}/handover")
public class HandoverController {
    private final HandoverService handovers;

    public HandoverController(HandoverService handovers) {
        this.handovers = handovers;
    }

    @PatchMapping("/ready")
    public ResponseEntity<Void> markReady(
            @PathVariable Long tenancyId,
            @RequestBody HandoverReadyRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        handovers.markReady(tenancyId, request, jwt);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/receipt")
    public ResponseEntity<Void> confirmReceipt(
            @PathVariable Long tenancyId,
            @Valid @RequestBody ConfirmRoomReceiptRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        handovers.confirmReceipt(tenancyId, request, jwt);
        return ResponseEntity.noContent().build();
    }
}
