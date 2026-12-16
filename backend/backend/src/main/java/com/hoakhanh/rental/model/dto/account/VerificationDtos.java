package com.hoakhanh.rental.model.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public final class VerificationDtos {
    private VerificationDtos() {}

    public record SubmitRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 20) String phone,
            @Size(max = 20) String idCardNumber,
            @NotBlank @Size(max = 255) String address,
            String documentNote
    ) {}

    public record ReviewRequest(String reason) {}

    public record Item(
            Long id, Long landlordId, String landlordName, String landlordEmail,
            String fullName, String phone, String idCardNumber, String address,
            String documentNote, String status, String reviewReason,
            OffsetDateTime reviewedAt, OffsetDateTime createdAt
    ) {}

    public record MyStatus(
            boolean verified, String latestStatus, List<Item> history
    ) {}
}
