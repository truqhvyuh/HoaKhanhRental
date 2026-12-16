package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.MeterReadingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

/** FR-28 ghi chi so, FR-29 nguoi thue xac nhan / phan hoi, FR-30 khoa va tra cuu. */
@Service
public class MeterReadingService {

    private final MeterReadingRepository readings;
    private final BillingAccess access;
    private final AuditService audit;

    public MeterReadingService(MeterReadingRepository readings,
                               BillingAccess access, AuditService audit) {
        this.readings = readings;
        this.access = access;
        this.audit = audit;
    }

    // ------------------------------------------------------------ FR-28

    @Transactional
    public MeterReadingResponse create(Long tenancyId,
                                       CreateMeterReadingRequest req, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, user);
        MeterReading r = saveReading(tenancy, req.period(), req.electricEnd(),
                req.waterEnd(), req.electricPhotoUrl(), req.waterPhotoUrl(),
                user, false);
        audit.log(user, "METER_READING_CREATE", "MeterReading", r.getId(),
                "period=" + req.period() + ", electricEnd=" + r.getElectricEnd());
        return MeterReadingResponse.from(r);
    }

    /**
     * Ghi (hoac, khi allowOverwrite, cap nhat) chi so cua mot ky.
     * Chi so dau lay tu ky truoc; so cuoi phai >= so dau; nuoc khoan theo
     * nguoi thi khong nhap chi so nuoc. Duoc FR-37 goi lai cho ky cuoi.
     */
    @Transactional
    public MeterReading saveReading(Tenancy tenancy, YearMonth period,
                                    BigDecimal electricEnd, BigDecimal waterEnd,
                                    String electricPhoto, String waterPhoto,
                                    User by, boolean allowOverwrite) {
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Tenancy is not active");
        }
        if (period.isBefore(YearMonth.from(tenancy.getMoveInDate()))) {
            throw bad("Period is before the move-in month");
        }
        if (period.isAfter(BillingTime.currentMonth())) {
            throw bad("Period is in the future");
        }
        LocalDate periodStart = period.atDay(1);

        MeterReading reading = readings
                .findByTenancy_IdAndPeriodMonth(tenancy.getId(), periodStart)
                .orElse(null);
        if (reading != null) {
            if (!allowOverwrite) {
                throw conflict("A reading already exists for this period");
            }
            if (reading.isLocked()) {
                throw conflict("Reading is locked");
            }
        } else {
            reading = new MeterReading();
            reading.setTenancy(tenancy);
            reading.setPeriodMonth(periodStart);
        }
        if (readings.existsByTenancy_IdAndPeriodMonthGreaterThan(
                tenancy.getId(), periodStart)) {
            throw conflict("A later period already has a reading");
        }

        applyValues(reading, tenancy, periodStart, electricEnd, waterEnd);
        reading.setElectricPhotoUrl(electricPhoto);
        reading.setWaterPhotoUrl(waterPhoto);
        reading.setRecordedBy(by);
        reading.setStatus(ReadingStatus.DRAFT);
        reading.setTenantFeedback(null);
        reading.setTenantRespondedAt(null);
        return readings.save(reading);
    }

    private void applyValues(MeterReading r, Tenancy tenancy,
                             LocalDate periodStart, BigDecimal electricEnd,
                             BigDecimal waterEnd) {
        MeterReading prev = readings
                .findFirstByTenancy_IdAndPeriodMonthLessThanOrderByPeriodMonthDesc(
                        tenancy.getId(), periodStart)
                .orElse(null);

        BigDecimal electricStart = prev != null
                ? prev.getElectricEnd() : tenancy.getInitialElectricReading();
        if (electricEnd.compareTo(electricStart) < 0) {
            throw bad("Electric end reading must be >= start reading ("
                    + electricStart + ")");
        }
        r.setElectricStart(electricStart);
        r.setElectricEnd(electricEnd);

        if (tenancy.getWaterMode() == WaterMode.PER_PERSON) {
            if (waterEnd != null) {
                throw bad("Water is charged per person: do not enter a water reading");
            }
            r.setWaterStart(null);
            r.setWaterEnd(null);
        } else {
            if (waterEnd == null) {
                throw bad("Water end reading is required");
            }
            BigDecimal waterStart = prev != null && prev.getWaterEnd() != null
                    ? prev.getWaterEnd() : tenancy.getInitialWaterReading();
            if (waterEnd.compareTo(waterStart) < 0) {
                throw bad("Water end reading must be >= start reading ("
                        + waterStart + ")");
            }
            r.setWaterStart(waterStart);
            r.setWaterEnd(waterEnd);
        }
    }

    // ------------------------------------------------------------ FR-29

    /** Quan ly sua chi so truoc khi khoa; sau khi sua, nguoi thue xac nhan lai. */
    @Transactional
    public MeterReadingResponse update(Long readingId,
                                       UpdateMeterReadingRequest req, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyIdOf(readingId), user);
        MeterReading r = load(readingId);
        if (r.isLocked()) {
            throw conflict("Reading is locked: use the invoice adjustment "
                    + "process (FR-35) instead");
        }
        if (readings.existsByTenancy_IdAndPeriodMonthGreaterThan(
                tenancy.getId(), r.getPeriodMonth())) {
            throw conflict("Only the latest reading can be edited");
        }
        String before = r.getElectricEnd() + "/" + r.getWaterEnd();
        applyValues(r, tenancy, r.getPeriodMonth(), req.electricEnd(),
                req.waterEnd());
        if (req.electricPhotoUrl() != null) {
            r.setElectricPhotoUrl(req.electricPhotoUrl());
        }
        if (req.waterPhotoUrl() != null) {
            r.setWaterPhotoUrl(req.waterPhotoUrl());
        }
        r.setRecordedBy(user);
        r.setStatus(ReadingStatus.DRAFT);
        r.setTenantRespondedAt(null);
        audit.log(user, "METER_READING_UPDATE", "MeterReading", r.getId(),
                "before=" + before + ", after=" + r.getElectricEnd() + "/"
                        + r.getWaterEnd());
        return MeterReadingResponse.from(readings.save(r));
    }

    @Transactional
    public MeterReadingResponse confirm(Long readingId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.lockForTenant(tenancyIdOf(readingId), user);
        MeterReading r = load(readingId);
        if (r.getStatus() != ReadingStatus.DRAFT) {
            throw conflict("Reading cannot be confirmed in status "
                    + r.getStatus());
        }
        r.setStatus(ReadingStatus.CONFIRMED);
        r.setTenantRespondedAt(OffsetDateTime.now());
        audit.log(user, "METER_READING_CONFIRM", "MeterReading", r.getId(), null);
        return MeterReadingResponse.from(readings.save(r));
    }

    @Transactional
    public MeterReadingResponse dispute(Long readingId,
                                        DisputeReadingRequest req, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.lockForTenant(tenancyIdOf(readingId), user);
        MeterReading r = load(readingId);
        if (r.getStatus() != ReadingStatus.DRAFT) {
            throw conflict("Reading cannot be disputed in status "
                    + r.getStatus());
        }
        r.setStatus(ReadingStatus.DISPUTED);
        r.setTenantFeedback(req.feedback().trim());
        r.setTenantRespondedAt(OffsetDateTime.now());
        audit.log(user, "METER_READING_DISPUTE", "MeterReading", r.getId(),
                r.getTenantFeedback());
        return MeterReadingResponse.from(readings.save(r));
    }

    // ------------------------------------------------------------ FR-30

    /** He thong khoa chi so khi chot hoa don; khong co thao tac khoa thu cong. */
    public void lock(MeterReading reading, Long invoiceId) {
        reading.setStatus(ReadingStatus.LOCKED);
        reading.setLockedAt(OffsetDateTime.now());
        reading.setLockedInvoiceId(invoiceId);
        readings.save(reading);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingResponse> history(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return readings.findByTenancy_IdOrderByPeriodMonthDesc(tenancyId)
                .stream().map(MeterReadingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MeterReadingResponse get(Long readingId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyIdOf(readingId), user);
        return MeterReadingResponse.from(load(readingId));
    }

    // ------------------------------------------------------------ helpers

    private Long tenancyIdOf(Long readingId) {
        return readings.findTenancyId(readingId)
                .orElseThrow(access::notFound);
    }

    private MeterReading load(Long id) {
        return readings.findById(id).orElseThrow(access::notFound);
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static ResponseStatusException conflict(String msg) {
        return new ResponseStatusException(HttpStatus.CONFLICT, msg);
    }
}
