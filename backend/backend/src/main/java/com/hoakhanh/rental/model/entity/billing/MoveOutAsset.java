package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "move_out_assets")
@Getter
@Setter
public class MoveOutAsset extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "move_out_request_id", nullable = false)
    private MoveOutRequest moveOutRequest;

    @Column(name = "asset_name", nullable = false, length = 150)
    private String assetName;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_condition", nullable = false, length = 20)
    private AssetCondition condition;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "estimated_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal estimatedCharge = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "checked_by", nullable = false)
    private User checkedBy;

    @Column(name = "checked_at", nullable = false)
    private OffsetDateTime checkedAt;
}
