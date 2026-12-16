package com.hoakhanh.rental.controller.account;

import com.hoakhanh.rental.model.dto.account.VerificationDtos;
import com.hoakhanh.rental.service.account.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class VerificationController {

    private final VerificationService service;

    public VerificationController(VerificationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/landlord/verification")
    public VerificationDtos.MyStatus myStatus(@AuthenticationPrincipal Jwt jwt) {
        return service.myStatus(jwt);
    }

    @PostMapping("/api/v1/landlord/verification")
    public ResponseEntity<VerificationDtos.Item> submit(
            @Valid @RequestBody VerificationDtos.SubmitRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.submit(request, jwt));
    }

    @GetMapping("/api/v1/admin/verifications/pending")
    public List<VerificationDtos.Item> pending(@AuthenticationPrincipal Jwt jwt) {
        return service.pendingForAdmin(jwt);
    }

    @PatchMapping("/api/v1/admin/verifications/{id}/approve")
    public VerificationDtos.Item approve(
            @PathVariable Long id,
            @RequestBody(required = false) VerificationDtos.ReviewRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.review(id, true, request, jwt);
    }

    @PatchMapping("/api/v1/admin/verifications/{id}/reject")
    public VerificationDtos.Item reject(
            @PathVariable Long id,
            @RequestBody(required = false) VerificationDtos.ReviewRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.review(id, false, request, jwt);
    }
}
