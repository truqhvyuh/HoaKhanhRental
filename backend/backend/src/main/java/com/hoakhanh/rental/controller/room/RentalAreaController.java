package com.hoakhanh.rental.controller.room;

import com.hoakhanh.rental.model.dto.room.AreaDtos;
import com.hoakhanh.rental.service.room.RentalAreaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/landlord/areas")
public class RentalAreaController {

    private final RentalAreaService service;

    public RentalAreaController(RentalAreaService service) {
        this.service = service;
    }

    @GetMapping
    public List<AreaDtos.Item> myAreas(@AuthenticationPrincipal Jwt jwt) {
        return service.myAreas(jwt);
    }

    @PostMapping
    public ResponseEntity<AreaDtos.Item> create(
            @Valid @RequestBody AreaDtos.SaveRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request, jwt));
    }

    @PutMapping("/{id}")
    public AreaDtos.Item update(@PathVariable Long id,
                                @Valid @RequestBody AreaDtos.SaveRequest request,
                                @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, request, jwt);
    }

    @PatchMapping("/{id}/activate")
    public AreaDtos.Item activate(@PathVariable Long id,
                                  @AuthenticationPrincipal Jwt jwt) {
        return service.setStatus(id, true, jwt);
    }

    @PatchMapping("/{id}/deactivate")
    public AreaDtos.Item deactivate(@PathVariable Long id,
                                    @AuthenticationPrincipal Jwt jwt) {
        return service.setStatus(id, false, jwt);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, jwt);
    }
}
