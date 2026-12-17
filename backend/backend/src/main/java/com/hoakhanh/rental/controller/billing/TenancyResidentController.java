package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.ResidentItem;
import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.ResidentRequest;
import com.hoakhanh.rental.service.billing.TenancyRosterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class TenancyResidentController {
    private final TenancyRosterService roster;

    public TenancyResidentController(TenancyRosterService roster) {
        this.roster = roster;
    }

    @GetMapping("/tenancies/{tenancyId}/residents")
    public List<ResidentItem> list(@PathVariable Long tenancyId,
                                   @AuthenticationPrincipal Jwt jwt) {
        return roster.residents(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/residents")
    @ResponseStatus(HttpStatus.CREATED)
    public ResidentItem add(@PathVariable Long tenancyId,
                            @Valid @RequestBody ResidentRequest body,
                            @AuthenticationPrincipal Jwt jwt) {
        return roster.addResident(tenancyId, body, jwt);
    }

    @DeleteMapping("/residents/{residentId}")
    public ResponseEntity<Void> remove(@PathVariable Long residentId,
                                       @AuthenticationPrincipal Jwt jwt) {
        roster.removeResident(residentId, jwt);
        return ResponseEntity.noContent().build();
    }
}
