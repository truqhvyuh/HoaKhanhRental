package com.hoakhanh.rental.controller.billing;

import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.Tenancy;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import com.hoakhanh.rental.service.billing.BillingAccess;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Diem doc bo sung cho giao dien hoa don: liet ke luot thue ma tai khoan
 * duoc xem. Backend FR-28..FR-37 chua co endpoint nay, giao dien khong the
 * biet ma luot thue de goi cac API con lai.
 */
@RestController
@RequestMapping("/api/v1/billing")
public class BillingOverviewController {

    private final BillingAccess access;
    private final TenancyRepository tenancies;

    public BillingOverviewController(BillingAccess access,
                                     TenancyRepository tenancies) {
        this.access = access;
        this.tenancies = tenancies;
    }

    public record TenancySummary(
            Long tenancyId,
            Long contractId,
            Long roomId,
            String roomTitle,
            String roomAddress,
            String tenantName,
            String tenantEmail,
            Long landlordId,
            String landlordName,
            BigDecimal monthlyRent,
            BigDecimal depositAmount,
            LocalDate contractStartDate,
            LocalDate contractEndDate,
            String contractStatus,
            LocalDate moveInDate,
            LocalDate moveOutDate,
            String tenancyStatus,
            String waterMode,
            Integer occupantCount,
            BigDecimal initialElectricReading,
            BigDecimal initialWaterReading,
            String handoverStatus,
            OffsetDateTime handoverReadyAt,
            OffsetDateTime handoverConfirmedAt,
            String handoverNote,
            boolean manager
    ) {
        static TenancySummary from(Tenancy t, boolean manager) {
            return new TenancySummary(
                    t.getId(), t.getContract().getId(), t.getRoom().getId(),
                    t.getRoom().getTitle(), t.getRoom().getAddress(),
                    t.getTenant().getFullName(), t.getTenant().getEmail(),
                    t.getRoom().getLandlord().getId(),
                    t.getRoom().getLandlord().getFullName(),
                    t.getContract().getMonthlyRent(),
                    t.getContract().getDepositAmount(),
                    t.getContract().getStartDate(), t.getContract().getEndDate(),
                    t.getContract().getStatus().name(),
                    t.getMoveInDate(), t.getMoveOutDate(),
                    t.getStatus().name(), t.getWaterMode().name(),
                    t.getOccupantCount(), t.getInitialElectricReading(),
                    t.getInitialWaterReading(), t.getHandoverStatus().name(),
                    t.getHandoverReadyAt(), t.getHandoverConfirmedAt(),
                    t.getHandoverNote(), manager);
        }
    }

    @GetMapping("/tenancies")
    @Transactional(readOnly = true)
    public List<TenancySummary> myTenancies(
            @AuthenticationPrincipal Jwt jwt) {
        User user = access.currentUser(jwt);
        List<Tenancy> result;
        if (user.getRole() == Role.ADMIN) {
            result = tenancies.findAll();
        } else if (user.getRole() == Role.LANDLORD) {
            result = tenancies.findByRoom_Landlord_IdOrderByIdDesc(user.getId());
        } else if (user.getRole() == Role.MANAGER) {
            result = tenancies.findAll().stream().filter(t -> access.manages(user, t)).toList();
        } else {
            result = tenancies.findByTenant_IdOrderByIdDesc(user.getId());
        }
        return result.stream()
                .map(t -> TenancySummary.from(t, access.manages(user, t)))
                .toList();
    }
}
