package com.hoakhanh.rental.model.entity.billing;

import com.hoakhanh.rental.model.entity.account.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "move_out_requests")
@Getter
@Setter
public class MoveOutRequest extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenancy_id", nullable = false)
    private Tenancy tenancy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private User requestedBy;

    @Column(name = "requested_date", nullable = false)
    private LocalDate requestedDate;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MoveOutStatus status = MoveOutStatus.REQUESTED;

    @Column(name = "inspection_note", columnDefinition = "TEXT")
    private String inspectionNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspected_by")
    private User inspectedBy;

    @Column(name = "inspected_at")
    private OffsetDateTime inspectedAt;

    @OneToMany(mappedBy = "moveOutRequest", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<MoveOutAsset> assets = new ArrayList<>();
}
