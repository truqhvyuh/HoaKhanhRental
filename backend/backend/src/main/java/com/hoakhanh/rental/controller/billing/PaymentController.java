package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-34: thanh toan va cong no. */
@RestController
@RequestMapping("/api/v1/billing")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/invoices/{invoiceId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResultResponse record(
            @PathVariable Long invoiceId,
            @Valid @RequestBody RecordPaymentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.record(invoiceId, request, jwt);
    }

    @GetMapping("/invoices/{invoiceId}/payments")
    public List<PaymentResponse> list(
            @PathVariable Long invoiceId, @AuthenticationPrincipal Jwt jwt) {
        return service.listForInvoice(invoiceId, jwt);
    }

    @PostMapping("/invoices/{invoiceId}/credit-allocations")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResultResponse allocateCredit(
            @PathVariable Long invoiceId,
            @Valid @RequestBody AllocateCreditRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.allocateCredit(invoiceId, request, jwt);
    }

    @GetMapping("/tenancies/{tenancyId}/debt")
    public DebtSummaryResponse debt(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.debt(tenancyId, jwt);
    }
}
