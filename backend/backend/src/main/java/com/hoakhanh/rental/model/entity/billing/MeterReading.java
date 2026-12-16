package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** ENT-15: Chi so dien nuoc theo ky. */
@Entity
@Table(name = "meter_readings")
@Getter
@Setter
public class MeterReading extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenancy_id", nullable = false)
    private Tenancy tenancy;

    /** Ngay dau thang cua ky. */
    @Column(name = "period_month", nullable = false)
    private LocalDate periodMonth;

    @Column(name = "electric_start", nullable = false, precision = 12, scale = 2)
    private BigDecimal electricStart;

    @Column(name = "electric_end", nullable = false, precision = 12, scale = 2)
    private BigDecimal electricEnd;

    @Column(name = "water_start", precision = 12, scale = 2)
    private BigDecimal waterStart;

    @Column(name = "water_end", precision = 12, scale = 2)
    private BigDecimal waterEnd;

    @Column(name = "electric_photo_url", columnDefinition = "TEXT")
    private String electricPhotoUrl;

    @Column(name = "water_photo_url", columnDefinition = "TEXT")
    private String waterPhotoUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReadingStatus status = ReadingStatus.DRAFT;

    @Column(name = "tenant_feedback", columnDefinition = "TEXT")
    private String tenantFeedback;

    @Column(name = "tenant_responded_at")
    private OffsetDateTime tenantRespondedAt;

    @Column(name = "locked_at")
    private OffsetDateTime lockedAt;

    @Column(name = "locked_invoice_id")
    private Long lockedInvoiceId;

    public boolean isLocked() {
        return status == ReadingStatus.LOCKED;
    }

    public BigDecimal electricUsage() {
        return electricEnd.subtract(electricStart);
    }

    public BigDecimal waterUsage() {
        return waterEnd == null ? null : waterEnd.subtract(waterStart);
    }
}
