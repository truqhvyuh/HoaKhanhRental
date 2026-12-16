package com.hoakhanh.rental.model.dto.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class AmenityDtos {
    private AmenityDtos() {}

    public record SaveRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 255) String description
    ) {}

    public record Item(
            Long id, String name, String description,
            boolean active, boolean inUse
    ) {}

    public record AssignRequest(@NotNull List<Long> amenityIds) {}
}
