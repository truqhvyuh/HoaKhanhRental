
package com.hoakhanh.rental.model.dto.account;

public record CurrentUserResponse(
        Long id,
        String fullName,
        String email,
        String role
) {
}
