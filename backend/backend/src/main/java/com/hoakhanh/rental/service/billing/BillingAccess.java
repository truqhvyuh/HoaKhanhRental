package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.billing.Tenancy;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Kiem tra quyen cho nhom chuc nang hoa don / thanh toan.
 * - Quan ly: ADMIN, hoac LANDLORD la chu cua phong thuoc luot thue.
 * - Nguoi thue: tai khoan la nguoi thue cua luot thue.
 * Moi thao tac ghi tien deu khoa dong luot thue de tuan tu hoa.
 */
@Component
public class BillingAccess {

    private final UserRepository userRepository;
    private final TenancyRepository tenancyRepository;
    private final JdbcTemplate jdbc;

    public BillingAccess(UserRepository userRepository,
                         TenancyRepository tenancyRepository,
                         JdbcTemplate jdbc) {
        this.userRepository = userRepository;
        this.tenancyRepository = tenancyRepository;
        this.jdbc = jdbc;
    }

    public User currentUser(Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid token subject");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User no longer exists"));
        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Account is inactive");
        }
        return user;
    }

    public boolean manages(User user, Tenancy tenancy) {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        if (user.getRole() == Role.LANDLORD
                && tenancy.getRoom().getLandlord().getId().equals(user.getId())) return true;
        if (user.getRole() == Role.MANAGER && tenancy.getRoom().getRentalAreaId() != null) {
            Long n = jdbc.queryForObject("SELECT count(*) FROM area_managers WHERE area_id=? AND manager_id=? AND active=TRUE", Long.class, tenancy.getRoom().getRentalAreaId(), user.getId());
            return n != null && n > 0;
        }
        return false;
    }

    public boolean isTenantOf(User user, Tenancy tenancy) {
        return tenancy.getTenant().getId().equals(user.getId());
    }

    /** Khoa luot thue va yeu cau quyen quan ly. */
    public Tenancy lockForManager(Long tenancyId, User user) {
        requireManagerRole(user);
        Tenancy tenancy = tenancyRepository.findByIdForUpdate(tenancyId)
                .orElseThrow(this::notFound);
        if (!manages(user, tenancy)) {
            throw notFound();
        }
        return tenancy;
    }

    /** Khoa luot thue va yeu cau la nguoi thue cua luot thue do. */
    public Tenancy lockForTenant(Long tenancyId, User user) {
        Tenancy tenancy = tenancyRepository.findByIdForUpdate(tenancyId)
                .orElseThrow(this::notFound);
        if (!isTenantOf(user, tenancy)) {
            throw notFound();
        }
        return tenancy;
    }

    /** Doc: quan ly hoac nguoi thue cua luot thue. */
    public Tenancy readable(Long tenancyId, User user) {
        Tenancy tenancy = tenancyRepository.findById(tenancyId)
                .orElseThrow(this::notFound);
        if (!manages(user, tenancy) && !isTenantOf(user, tenancy)) {
            throw notFound();
        }
        return tenancy;
    }

    public void requireManagerRole(User user) {
        if (user.getRole() != Role.LANDLORD && user.getRole() != Role.ADMIN && user.getRole() != Role.MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Landlord or admin access required");
        }
    }

    public ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found");
    }
}
