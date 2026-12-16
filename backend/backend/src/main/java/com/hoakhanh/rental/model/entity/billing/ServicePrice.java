package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** ENT-06: Dich vu va don gia (co lich su hieu luc). */
@Entity
@Table(name = "service_prices")
@Getter
@Setter
public class ServicePrice {

    public static final String ELECTRIC = "ELECTRIC";
    public static final String WATER_METER = "WATER_METER";
    public static final String WATER_PER_PERSON = "WATER_PER_PERSON";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "landlord_id", nullable = false)
    private User landlord;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    /** KWH, M3, MONTH hoac PERSON. */
    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private boolean mandatory = true;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public boolean isEffectiveOn(LocalDate date) {
        return !effectiveFrom.isAfter(date)
                && (effectiveTo == null || !effectiveTo.isBefore(date));
    }
}
