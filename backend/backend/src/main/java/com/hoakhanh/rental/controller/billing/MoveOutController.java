package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.service.billing.MoveOutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class MoveOutController {
    private final MoveOutService moveOuts;

    public MoveOutController(MoveOutService moveOuts) {
        this.moveOuts = moveOuts;
    }

    @GetMapping("/tenancies/{tenancyId}/move-outs")
    public List<MoveOutItem> list(@PathVariable Long tenancyId,
                                  @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.list(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/move-outs")
    @ResponseStatus(HttpStatus.CREATED)
    public MoveOutItem request(@PathVariable Long tenancyId,
                               @Valid @RequestBody MoveOutCreateRequest body,
                               @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.request(tenancyId, body, jwt);
    }

    @PatchMapping("/move-outs/{requestId}/schedule")
    public MoveOutItem schedule(@PathVariable Long requestId,
                                @Valid @RequestBody MoveOutScheduleRequest body,
                                @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.schedule(requestId, body, jwt);
    }

    @PostMapping("/move-outs/{requestId}/assets")
    public MoveOutItem addAsset(@PathVariable Long requestId,
                                @Valid @RequestBody AssetRequest body,
                                @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.addAsset(requestId, body, jwt);
    }

    @PatchMapping("/move-outs/{requestId}/inspect")
    public MoveOutItem inspect(@PathVariable Long requestId,
                               @RequestBody InspectionCompleteRequest body,
                               @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.completeInspection(requestId, body, jwt);
    }

    @PatchMapping("/move-outs/{requestId}/cancel")
    public MoveOutItem cancel(@PathVariable Long requestId,
                              @AuthenticationPrincipal Jwt jwt) {
        return moveOuts.cancel(requestId, jwt);
    }
}
