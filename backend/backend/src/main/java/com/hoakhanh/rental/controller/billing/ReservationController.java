package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.service.billing.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping("/rooms/{roomId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@PathVariable Long roomId,
                                      @Valid @RequestBody CreateReservationRequest request,
                                      @AuthenticationPrincipal Jwt jwt) {
        return service.create(roomId, request, jwt);
    }

    @GetMapping("/mine")
    public List<ReservationResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(jwt);
    }

    @GetMapping("/landlord")
    public List<ReservationResponse> forLandlord(@AuthenticationPrincipal Jwt jwt) {
        return service.forLandlord(jwt);
    }

    @PatchMapping("/{id}/confirm")
    public ReservationResponse confirm(@PathVariable Long id,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.confirm(id, jwt);
    }

    @PatchMapping("/{id}/reject")
    public ReservationResponse reject(@PathVariable Long id,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.reject(id, jwt);
    }

    @PatchMapping("/{id}/confirm-deposit")
    public ReservationResponse confirmDeposit(@PathVariable Long id,
                                              @AuthenticationPrincipal Jwt jwt) {
        return service.confirmDeposit(id, jwt);
    }

    @PatchMapping("/{id}/cancel")
    public ReservationResponse cancel(@PathVariable Long id,
                                      @AuthenticationPrincipal Jwt jwt) {
        return service.cancel(id, jwt);
    }

    @PostMapping("/process-expired")
    public void processExpired(@AuthenticationPrincipal Jwt jwt) {
        com.hoakhanh.rental.model.entity.account.User user =
                service.requireCurrentUser(jwt);
        if (user.getRole() != com.hoakhanh.rental.model.entity.account.Role.ADMIN
                && user.getRole() != com.hoakhanh.rental.model.entity.account.Role.LANDLORD) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "Tài khoản không có quyền xử lý yêu cầu hết hạn");
        }
        service.processExpired();
    }
}
