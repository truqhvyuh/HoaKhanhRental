package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-35: phan anh hoa don va hoa don dieu chinh. */
@RestController
@RequestMapping("/api/v1/billing")
public class InvoiceDisputeController {

    private final InvoiceDisputeService service;

    public InvoiceDisputeController(InvoiceDisputeService service) {
        this.service = service;
    }

    /** Nguoi thue phan anh. */
    @PostMapping("/invoices/{invoiceId}/disputes")
    @ResponseStatus(HttpStatus.CREATED)
    public DisputeResponse raise(
            @PathVariable Long invoiceId,
            @Valid @RequestBody RaiseDisputeRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.raise(invoiceId, request, jwt);
    }

    @GetMapping("/invoices/{invoiceId}/disputes")
    public List<DisputeResponse> listForInvoice(
            @PathVariable Long invoiceId, @AuthenticationPrincipal Jwt jwt) {
        return service.listForInvoice(invoiceId, jwt);
    }

    @GetMapping("/tenancies/{tenancyId}/disputes")
    public List<DisputeResponse> listForTenancy(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.listForTenancy(tenancyId, jwt);
    }

    /** Chu tro / quan ly xu ly: tu choi hoac lap hoa don dieu chinh. */
    @PostMapping("/disputes/{disputeId}/resolve")
    public DisputeResponse resolve(
            @PathVariable Long disputeId,
            @Valid @RequestBody ResolveDisputeRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.resolve(disputeId, request, jwt);
    }
}
