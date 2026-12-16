package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.service.billing.TenancyRosterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class TenancyVehicleController {
    private final TenancyRosterService roster;

    public TenancyVehicleController(TenancyRosterService roster) {
        this.roster = roster;
    }

    @GetMapping("/tenancies/{tenancyId}/vehicles")
    public List<VehicleItem> list(@PathVariable Long tenancyId,
                                  @AuthenticationPrincipal Jwt jwt) {
        return roster.vehicles(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleItem register(@PathVariable Long tenancyId,
                                @Valid @RequestBody VehicleCreateRequest body,
                                @AuthenticationPrincipal Jwt jwt) {
        return roster.registerVehicle(tenancyId, body, jwt);
    }

    @PatchMapping("/vehicles/{vehicleId}/decision")
    public VehicleItem decide(@PathVariable Long vehicleId,
                              @Valid @RequestBody VehicleDecisionRequest body,
                              @AuthenticationPrincipal Jwt jwt) {
        return roster.decideVehicle(vehicleId, body, jwt);
    }

    @PatchMapping("/vehicles/{vehicleId}/remove")
    public VehicleItem remove(@PathVariable Long vehicleId,
                              @AuthenticationPrincipal Jwt jwt) {
        return roster.removeVehicle(vehicleId, jwt);
    }
}
