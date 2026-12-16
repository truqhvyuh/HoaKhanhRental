package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-37: quyet toan khi tra phong va hoan coc. */
@RestController
@RequestMapping("/api/v1/billing/tenancies/{tenancyId}/settlement")
public class SettlementController {

    private final SettlementService service;

    public SettlementController(SettlementService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse create(
            @PathVariable Long tenancyId,
            @Valid @RequestBody CreateSettlementRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.create(tenancyId, request, jwt);
    }

    /** Chu tro, quan ly, nguoi thue (doi chieu) xem quyet toan. */
    @GetMapping
    public SettlementResponse get(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(tenancyId, jwt);
    }

    @PostMapping("/refund")
    public SettlementResponse refund(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.refund(tenancyId, jwt);
    }

    @PostMapping("/complete")
    public SettlementResponse complete(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.complete(tenancyId, jwt);
    }
}
