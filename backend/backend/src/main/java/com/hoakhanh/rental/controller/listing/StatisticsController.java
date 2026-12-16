package com.hoakhanh.rental.controller.listing;

import com.hoakhanh.rental.model.dto.listing.StatisticsDtos;
import com.hoakhanh.rental.service.listing.StatisticsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatisticsController {

    private final StatisticsService service;

    public StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/statistics")
    public StatisticsDtos.Statistics statistics(
            @AuthenticationPrincipal Jwt jwt) {
        return service.statistics(jwt);
    }

    @GetMapping("/api/v1/operations")
    public StatisticsDtos.Operations operations(
            @AuthenticationPrincipal Jwt jwt) {
        return service.operations(jwt);
    }
}
