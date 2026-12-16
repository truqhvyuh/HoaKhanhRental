package com.hoakhanh.rental.controller.listing;

import com.hoakhanh.rental.model.dto.listing.ReportDtos;
import com.hoakhanh.rental.service.listing.ListingReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ListingReportController {

    private final ListingReportService service;

    public ListingReportController(ListingReportService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/rooms/{roomId}/reports")
    public ResponseEntity<ReportDtos.Item> report(
            @PathVariable Long roomId,
            @Valid @RequestBody ReportDtos.CreateRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.report(roomId, request, jwt));
    }

    @GetMapping("/api/v1/admin/reports/pending")
    public List<ReportDtos.Item> pending(@AuthenticationPrincipal Jwt jwt) {
        return service.pendingForAdmin(jwt);
    }

    @PatchMapping("/api/v1/admin/reports/{id}/resolve")
    public ReportDtos.Item resolve(
            @PathVariable Long id,
            @Valid @RequestBody ReportDtos.ResolveRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.resolve(id, request, jwt);
    }
}
