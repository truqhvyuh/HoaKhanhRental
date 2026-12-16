package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-36: tien coc hop dong. */
@RestController
@RequestMapping("/api/v1/billing/contracts/{contractId}/deposit")
public class DepositController {

    private final DepositService service;

    public DepositController(DepositService service) {
        this.service = service;
    }

    @GetMapping
    public DepositLedgerResponse ledger(
            @PathVariable Long contractId, @AuthenticationPrincipal Jwt jwt) {
        return service.ledger(contractId, jwt);
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public DepositTxResponse record(
            @PathVariable Long contractId,
            @Valid @RequestBody DepositTxRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.record(contractId, request, jwt);
    }
}
