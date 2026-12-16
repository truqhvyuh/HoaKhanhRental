package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.entity.billing.TenancyVehicle;
import com.hoakhanh.rental.model.repository.billing.TenancyVehicleRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Component
public class ParkingChargeCalculator {
    private final TenancyVehicleRepository vehicles;

    public ParkingChargeCalculator(TenancyVehicleRepository vehicles) {
        this.vehicles = vehicles;
    }

    public List<InvoiceCalculator.Charge> charges(
            Long tenancyId, YearMonth period, LocalDate chargeEnd) {
        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = chargeEnd.isBefore(period.atEndOfMonth())
                ? chargeEnd : period.atEndOfMonth();
        List<InvoiceCalculator.Charge> result = new ArrayList<>();
        for (TenancyVehicle vehicle
                : vehicles.findByTenancy_IdOrderByCreatedAtDesc(tenancyId)) {
            LocalDate approved = vehicle.getApprovedAt() == null
                    ? null : vehicle.getApprovedAt().toLocalDate();
            LocalDate removed = vehicle.getRemovedAt() == null
                    ? periodEnd : vehicle.getRemovedAt().toLocalDate();
            if (vehicle.getMonthlyParkingFee().signum() <= 0
                    || approved == null || approved.isAfter(periodEnd)
                    || removed.isBefore(periodStart)) {
                continue;
            }
            LocalDate activeStart = approved.isAfter(periodStart)
                    ? approved : periodStart;
            LocalDate activeEnd = removed.isBefore(periodEnd) ? removed : periodEnd;
            long activeDays = ChronoUnit.DAYS.between(activeStart, activeEnd) + 1;
            if (activeDays <= 0) continue;
            BigDecimal fee = vehicle.getMonthlyParkingFee();
            BigDecimal amount = InvoiceCalculator.money(fee
                    .multiply(BigDecimal.valueOf(activeDays))
                    .divide(BigDecimal.valueOf(period.lengthOfMonth()), 6,
                            RoundingMode.HALF_UP));
            result.add(new InvoiceCalculator.Charge(
                    "Phí gửi xe - " + vehicle.getLicensePlate(),
                    BigDecimal.ONE, fee, amount, null));
        }
        return result;
    }
}
