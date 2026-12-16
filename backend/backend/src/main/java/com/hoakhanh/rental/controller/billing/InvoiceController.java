package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-33: hoa don thang. */
@RestController
@RequestMapping("/api/v1/billing")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @PostMapping("/tenancies/{tenancyId}/invoices/monthly")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse createMonthlyDraft(
            @PathVariable Long tenancyId,
            @Valid @RequestBody CreateMonthlyInvoiceRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.createMonthlyDraft(tenancyId, request, jwt);
    }

    @GetMapping("/tenancies/{tenancyId}/invoices")
    public List<InvoiceResponse> list(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.list(tenancyId, jwt);
    }

    @GetMapping("/invoices/{id}")
    public InvoiceResponse get(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, jwt);
    }

    /** Chot hoa don (khoa chi so cua ky). */
    @PostMapping("/invoices/{id}/issue")
    public InvoiceResponse issue(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.issue(id, jwt);
    }

    @PostMapping("/invoices/{id}/cancel")
    public InvoiceResponse cancelDraft(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.cancelDraft(id, jwt);
    }
}
