package com.hoakhanh.rental.model.dto.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AreaDtos {
    private AreaDtos() {}

    public record SaveRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 255) String address,
            String rules,
            @Size(max = 100) String viewingHours,
            Double latitude,
            Double longitude
    ) {}

    public record Item(
            Long id, Long landlordId, String name, String address,
            String rules, String viewingHours, String status, long roomCount,
            Double latitude, Double longitude
    ) {}
}
