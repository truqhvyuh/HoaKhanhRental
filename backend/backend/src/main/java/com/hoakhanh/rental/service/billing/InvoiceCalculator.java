package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.ServicePriceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tinh cac dong phi cua hoa don (FR-33, dung lai cho FR-37):
 * tien phong, dien, nuoc, phi bat buoc, theo don gia hieu luc tai ngay chot ky.
 * Ky dau / ky cuoi tinh theo so ngay o thuc te.
 */
@Component
public class InvoiceCalculator {

    private static final Set<String> SPECIAL_CODES = Set.of(
            ServicePrice.ELECTRIC,
            ServicePrice.WATER_METER,
            ServicePrice.WATER_PER_PERSON);

    private final ServicePriceRepository priceRepository;

    public InvoiceCalculator(ServicePriceRepository priceRepository) {
        this.priceRepository = priceRepository;
    }

    public record Charge(
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal amount,
            ServicePrice servicePrice
    ) {}

    /**
     * @param periodStart ngay dau thang cua ky
     * @param chargeEnd   ngay cuoi tinh phi (cuoi thang, hoac ngay tra phong)
     */
    public List<Charge> charges(Tenancy tenancy, MeterReading reading,
                                LocalDate periodStart, LocalDate chargeEnd) {
        Contract contract = tenancy.getContract();
        Long landlordId = tenancy.getRoom().getLandlord().getId();

        LocalDate stayStart = tenancy.getMoveInDate().isAfter(periodStart)
                ? tenancy.getMoveInDate() : periodStart;
        long days = ChronoUnit.DAYS.between(stayStart, chargeEnd) + 1;
        int daysInMonth = periodStart.lengthOfMonth();
        if (days <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tenancy has no occupied days in this period");
        }
        if (days > daysInMonth) {
            days = daysInMonth;
        }
        boolean prorated = days < daysInMonth;
        String dayNote = prorated ? " (" + days + "/" + daysInMonth + " ngày)" : "";

        List<Charge> result = new ArrayList<>();

        // Tien phong
        BigDecimal rent = contract.getMonthlyRent();
        result.add(new Charge("Tiền phòng" + dayNote, BigDecimal.ONE, rent,
                prorate(rent, days, daysInMonth), null));

        // Tien dien
        ServicePrice electric = requirePrice(landlordId,
                ServicePrice.ELECTRIC, chargeEnd);
        BigDecimal kwh = reading.electricUsage();
        result.add(new Charge("Tiền điện", kwh, electric.getUnitPrice(),
                money(kwh.multiply(electric.getUnitPrice())), electric));

        // Tien nuoc
        if (tenancy.getWaterMode() == WaterMode.METERED) {
            if (reading.getWaterEnd() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Water reading is missing");
            }
            ServicePrice water = requirePrice(landlordId,
                    ServicePrice.WATER_METER, chargeEnd);
            BigDecimal m3 = reading.waterUsage();
            result.add(new Charge("Tiền nước", m3, water.getUnitPrice(),
                    money(m3.multiply(water.getUnitPrice())), water));
        } else {
            ServicePrice water = requirePrice(landlordId,
                    ServicePrice.WATER_PER_PERSON, chargeEnd);
            BigDecimal persons = BigDecimal.valueOf(tenancy.getOccupantCount());
            result.add(new Charge("Tiền nước (khoán theo người)", persons,
                    water.getUnitPrice(),
                    money(persons.multiply(water.getUnitPrice())), water));
        }

        // Cac phi bat buoc khac (rac, internet, ...)
        Map<String, ServicePrice> latest = new LinkedHashMap<>();
        for (ServicePrice sp : priceRepository
                .findByLandlord_IdAndMandatoryTrueOrderByEffectiveFromDesc(
                        landlordId)) {
            if (!SPECIAL_CODES.contains(sp.getCode())
                    && sp.isEffectiveOn(chargeEnd)) {
                latest.putIfAbsent(sp.getCode(), sp);
            }
        }
        for (ServicePrice sp : latest.values()) {
            boolean perPerson = "PERSON".equals(sp.getUnit());
            BigDecimal qty = perPerson
                    ? BigDecimal.valueOf(tenancy.getOccupantCount())
                    : BigDecimal.ONE;
            BigDecimal base = sp.getUnitPrice().multiply(qty);
            result.add(new Charge(sp.getName() + dayNote, qty, sp.getUnitPrice(),
                    prorate(base, days, daysInMonth), sp));
        }
        return result;
    }

    private ServicePrice requirePrice(Long landlordId, String code,
                                      LocalDate date) {
        return priceRepository
                .findByLandlord_IdAndCodeOrderByEffectiveFromDesc(landlordId, code)
                .stream()
                .filter(p -> p.isEffectiveOn(date))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "No valid service price for " + code + " on " + date));
    }

    private static BigDecimal prorate(BigDecimal amount, long days,
                                      int daysInMonth) {
        if (days >= daysInMonth) {
            return money(amount);
        }
        return money(amount.multiply(BigDecimal.valueOf(days))
                .divide(BigDecimal.valueOf(daysInMonth), 6, RoundingMode.HALF_UP));
    }

    /** Lam tron den dong. */
    public static BigDecimal money(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP).setScale(2);
    }
}
