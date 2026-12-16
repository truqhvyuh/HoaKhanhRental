package com.hoakhanh.rental.controller.room;

import com.hoakhanh.rental.model.dto.room.ServiceDtos;
import com.hoakhanh.rental.service.room.AreaServiceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AreaServiceController {

    private final AreaServiceService service;

    public AreaServiceController(AreaServiceService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/landlord/areas/{areaId}/services")
    public List<ServiceDtos.Item> list(@PathVariable Long areaId,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.listByArea(areaId, jwt);
    }

    @PostMapping("/api/v1/landlord/areas/{areaId}/services")
    public ResponseEntity<ServiceDtos.Item> create(
            @PathVariable Long areaId,
            @Valid @RequestBody ServiceDtos.CreateServiceRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(areaId, request, jwt));
    }

    @PostMapping("/api/v1/landlord/services/{serviceId}/prices")
    public ServiceDtos.Item changePrice(
            @PathVariable Long serviceId,
            @Valid @RequestBody ServiceDtos.ChangePriceRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.changePrice(serviceId, request, jwt);
    }

    @PatchMapping("/api/v1/landlord/services/{serviceId}/activate")
    public ServiceDtos.Item activate(@PathVariable Long serviceId,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(serviceId, true, jwt);
    }

    @PatchMapping("/api/v1/landlord/services/{serviceId}/deactivate")
    public ServiceDtos.Item deactivate(@PathVariable Long serviceId,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.setActive(serviceId, false, jwt);
    }
}
