package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** ENT-12: Luot thue (qua trinh o thuc te). */
@Entity
@Table(name = "tenancies")
@Getter
@Setter
public class Tenancy extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false, unique = true)
    private Contract contract;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @Column(name = "move_in_date", nullable = false)
    private LocalDate moveInDate;

    @Column(name = "move_out_date")
    private LocalDate moveOutDate;

    @Column(name = "initial_electric_reading", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal initialElectricReading = BigDecimal.ZERO;

    @Column(name = "initial_water_reading", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal initialWaterReading = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "water_mode", nullable = false, length = 20)
    private WaterMode waterMode = WaterMode.METERED;

    @Column(name = "occupant_count", nullable = false)
    private Integer occupantCount = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TenancyStatus status = TenancyStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "handover_status", nullable = false, length = 24)
    private HandoverStatus handoverStatus = HandoverStatus.SCHEDULED;

    @Column(name = "handover_ready_at")
    private OffsetDateTime handoverReadyAt;

    @Column(name = "handover_confirmed_at")
    private OffsetDateTime handoverConfirmedAt;

    @Column(name = "handover_note", columnDefinition = "TEXT")
    private String handoverNote;
}
