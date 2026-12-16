package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Quyet toan khi tra phong va hoan coc (FR-37). */
@Entity
@Table(name = "settlements")
@Getter
@Setter
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenancy_id", nullable = false, unique = true)
    private Tenancy tenancy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "settlement_invoice_id", nullable = false)
    private Invoice settlementInvoice;

    @Column(name = "move_out_date", nullable = false)
    private LocalDate moveOutDate;

    @Column(name = "total_due", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalDue;

    @Column(name = "deposit_balance_before", nullable = false,
            precision = 14, scale = 2)
    private BigDecimal depositBalanceBefore;

    @Column(name = "offset_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal offsetAmount;

    @Column(name = "refund_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "collect_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal collectAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SettlementResult result;

    @Column(name = "refund_recorded", nullable = false)
    private boolean refundRecorded = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SettlementStatus status = SettlementStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;
}
