package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.ContractService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing/contracts")
public class ContractController {
    private final ContractService service;

    public ContractController(ContractService service) {
        this.service = service;
    }

    @GetMapping
    public List<ContractResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(jwt);
    }

    @PostMapping("/from-reservation/{reservationId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ContractResponse createFromReservation(
            @PathVariable Long reservationId,
            @Valid @RequestBody CreateContractRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.createFromReservation(reservationId, request, jwt);
    }

    @PatchMapping("/{contractId}/extend")
    public ContractResponse extend(
            @PathVariable Long contractId,
            @Valid @RequestBody ExtendContractRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.extend(contractId, request, jwt);
    }
}
