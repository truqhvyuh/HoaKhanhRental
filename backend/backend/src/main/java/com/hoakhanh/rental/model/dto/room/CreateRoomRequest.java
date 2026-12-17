
package com.hoakhanh.rental.model.dto.room;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRoomRequest(

        @NotBlank
        @Size(max = 200)
        String title,

        @NotBlank
        @Size(max = 255)
        String address,

        @Size(max = 150)
        String areaName,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 6, fraction = 2)
        BigDecimal areaSqm,

        @NotNull
        @Min(1)
        Integer maxOccupants,

        String description,

        Long rentalAreaId,

        @Size(max = 50)
        String roomNumber

) {}
