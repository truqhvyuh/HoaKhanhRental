package com.hoakhanh.rental.model.dto.listing;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RoomResponse(
        Long id, String title, String description, String address,
        String areaName, BigDecimal price, BigDecimal areaSqm,
        Integer maxOccupants, Double distanceKm,
        OffsetDateTime listingExpiresAt, Double averageRating,
        long reviewCount, Double latitude, Double longitude
) {}
