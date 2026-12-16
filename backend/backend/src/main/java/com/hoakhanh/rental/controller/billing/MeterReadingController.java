package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-28, FR-29, FR-30: chi so dien nuoc. */
@RestController
@RequestMapping("/api/v1/billing")
public class MeterReadingController {

    private final MeterReadingService service;

    public MeterReadingController(MeterReadingService service) {
        this.service = service;
    }

    /** FR-28: chu tro / quan ly ghi chi so cua ky. */
    @PostMapping("/tenancies/{tenancyId}/meter-readings")
    @ResponseStatus(HttpStatus.CREATED)
    public MeterReadingResponse create(
            @PathVariable Long tenancyId,
            @Valid @RequestBody CreateMeterReadingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.create(tenancyId, request, jwt);
    }

    /** FR-30: tra cuu lich su chi so (chu tro, quan ly, nguoi thue). */
    @GetMapping("/tenancies/{tenancyId}/meter-readings")
    public List<MeterReadingResponse> history(
            @PathVariable Long tenancyId, @AuthenticationPrincipal Jwt jwt) {
        return service.history(tenancyId, jwt);
    }

    @GetMapping("/meter-readings/{id}")
    public MeterReadingResponse get(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, jwt);
    }

    /** FR-29: quan ly sua chi so truoc khi khoa. */
    @PutMapping("/meter-readings/{id}")
    public MeterReadingResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMeterReadingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, request, jwt);
    }

    /** FR-29: nguoi thue xac nhan chi so. */
    @PostMapping("/meter-readings/{id}/confirm")
    public MeterReadingResponse confirm(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.confirm(id, jwt);
    }

    /** FR-29: nguoi thue gui phan hoi (khong sua truc tiep so do). */
    @PostMapping("/meter-readings/{id}/dispute")
    public MeterReadingResponse dispute(
            @PathVariable Long id,
            @Valid @RequestBody DisputeReadingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.dispute(id, request, jwt);
    }
}
