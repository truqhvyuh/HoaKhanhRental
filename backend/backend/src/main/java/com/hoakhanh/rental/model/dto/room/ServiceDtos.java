package com.hoakhanh.rental.model.dto.room;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ServiceDtos {
    private ServiceDtos() {}

    public record CreateServiceRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 30) String unit,
            @NotBlank String billingMethod,
            @NotNull @DecimalMin("0") BigDecimal price,
            @NotNull LocalDate effectiveFrom
    ) {}

    public record ChangePriceRequest(
            @NotNull @DecimalMin("0") BigDecimal price,
            @NotNull LocalDate effectiveFrom
    ) {}

    public record PriceItem(
            Long id, BigDecimal price,
            LocalDate effectiveFrom, LocalDate effectiveTo
    ) {}

    public record Item(
            Long id, Long rentalAreaId, String name, String unit,
            String billingMethod, boolean active,
            BigDecimal currentPrice, List<PriceItem> priceHistory
    ) {}
}
