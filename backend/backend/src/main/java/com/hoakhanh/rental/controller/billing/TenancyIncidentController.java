package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.service.billing.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class TenancyIncidentController {
    private final IncidentService incidents;

    public TenancyIncidentController(IncidentService incidents) {
        this.incidents = incidents;
    }

    @GetMapping("/tenancies/{tenancyId}/incidents")
    public List<IncidentItem> list(@PathVariable Long tenancyId,
                                   @AuthenticationPrincipal Jwt jwt) {
        return incidents.list(tenancyId, jwt);
    }

    @PostMapping("/tenancies/{tenancyId}/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentItem create(@PathVariable Long tenancyId,
                               @Valid @RequestBody IncidentCreateRequest body,
                               @AuthenticationPrincipal Jwt jwt) {
        return incidents.create(tenancyId, body, jwt);
    }

    @PatchMapping("/incidents/{incidentId}/assign")
    public IncidentItem assign(@PathVariable Long incidentId,
                               @Valid @RequestBody IncidentAssignRequest body,
                               @AuthenticationPrincipal Jwt jwt) {
        return incidents.assign(incidentId, body, jwt);
    }

    @PatchMapping("/incidents/{incidentId}/progress")
    public IncidentItem progress(@PathVariable Long incidentId,
                                 @Valid @RequestBody IncidentProgressRequest body,
                                 @AuthenticationPrincipal Jwt jwt) {
        return incidents.progress(incidentId, body, jwt);
    }
}
