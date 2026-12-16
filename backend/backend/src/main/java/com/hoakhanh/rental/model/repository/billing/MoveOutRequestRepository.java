package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.MoveOutRequest;
import com.hoakhanh.rental.model.entity.billing.MoveOutStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MoveOutRequestRepository extends JpaRepository<MoveOutRequest, Long> {
    List<MoveOutRequest> findByTenancy_IdOrderByCreatedAtDesc(Long tenancyId);
    List<MoveOutRequest> findByTenancy_IdAndStatusOrderByCreatedAtDesc(
            Long tenancyId, MoveOutStatus status);
    boolean existsByTenancy_IdAndStatusIn(Long tenancyId, List<MoveOutStatus> statuses);
}
