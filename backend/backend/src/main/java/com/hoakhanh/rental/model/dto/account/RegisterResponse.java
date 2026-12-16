
package com.hoakhanh.rental.model.dto.account;

public record RegisterResponse(
        Long id,
        String fullName,
        String email,
        String role,
        String message
) {
}
