package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "tenancy_vehicles")
@Getter
@Setter
public class TenancyVehicle extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenancy_id", nullable = false)
    private Tenancy tenancy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by", nullable = false)
    private User registeredBy;

    @Column(name = "license_plate", nullable = false, length = 30)
    private String licensePlate;

    @Column(name = "vehicle_type", nullable = false, length = 30)
    private String vehicleType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "monthly_parking_fee", nullable = false,
            precision = 14, scale = 2)
    private BigDecimal monthlyParkingFee = BigDecimal.ZERO;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "removed_at")
    private OffsetDateTime removedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleStatus status = VehicleStatus.PENDING;

    @Column(name = "decision_note", columnDefinition = "TEXT")
    private String decisionNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;
}
