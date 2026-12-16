package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.entity.billing.TenancyVehicle;
import com.hoakhanh.rental.model.repository.billing.TenancyVehicleRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParkingChargeCalculatorTest {

    @Test
    void proratesParkingFeeFromApprovalThroughRemovalDate() {
        TenancyVehicle vehicle = new TenancyVehicle();
        vehicle.setLicensePlate("43A-12345");
        vehicle.setMonthlyParkingFee(new BigDecimal("280"));
        vehicle.setApprovedAt(OffsetDateTime.parse("2026-02-15T10:00:00Z"));
        vehicle.setRemovedAt(OffsetDateTime.parse("2026-02-28T10:00:00Z"));

        TenancyVehicleRepository repository = mock(TenancyVehicleRepository.class);
        when(repository.findByTenancy_IdOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(vehicle));

        List<InvoiceCalculator.Charge> charges =
                new ParkingChargeCalculator(repository).charges(
                        7L, YearMonth.of(2026, 2), YearMonth.of(2026, 2).atEndOfMonth());

        assertEquals(1, charges.size());
        assertEquals(new BigDecimal("140.00"), charges.get(0).amount());
    }

    @Test
    void doesNotBillParkingBeforeVehicleApproval() {
        TenancyVehicle vehicle = new TenancyVehicle();
        vehicle.setLicensePlate("43A-12345");
        vehicle.setMonthlyParkingFee(new BigDecimal("280"));
        vehicle.setApprovedAt(OffsetDateTime.parse("2026-03-01T10:00:00Z"));

        TenancyVehicleRepository repository = mock(TenancyVehicleRepository.class);
        when(repository.findByTenancy_IdOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(vehicle));

        List<InvoiceCalculator.Charge> charges =
                new ParkingChargeCalculator(repository).charges(
                        7L, YearMonth.of(2026, 2), YearMonth.of(2026, 2).atEndOfMonth());

        assertEquals(0, charges.size());
    }
}
