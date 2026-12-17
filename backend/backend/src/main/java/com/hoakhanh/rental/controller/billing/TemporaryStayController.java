package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.service.billing.TemporaryStayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class TemporaryStayController {
    private final TemporaryStayService stays;

    public TemporaryStayController(TemporaryStayService stays) {
        this.stays = stays;
    }

    @GetMapping("/tenancies/{tenancyId}/temporary-stays")
    public List<TemporaryStayItem> list(@PathVariable Long tenancyId,
                                        @AuthenticationPrincipal Jwt jwt) {
        return stays.list(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/temporary-stays")
    @ResponseStatus(HttpStatus.CREATED)
    public TemporaryStayItem register(
            @PathVariable Long tenancyId,
            @Valid @RequestBody TemporaryStayRequest body,
            @AuthenticationPrincipal Jwt jwt) {
        return stays.register(tenancyId, body, jwt);
    }

    @PatchMapping("/temporary-stays/{stayId}/decision")
    public TemporaryStayItem decide(@PathVariable Long stayId,
                                    @Valid @RequestBody TemporaryStayDecision body,
                                    @AuthenticationPrincipal Jwt jwt) {
        return stays.decide(stayId, body, jwt);
    }

    @PatchMapping("/temporary-stays/{stayId}/complete")
    public TemporaryStayItem complete(@PathVariable Long stayId,
                                      @AuthenticationPrincipal Jwt jwt) {
        return stays.complete(stayId, jwt);
    }
}
