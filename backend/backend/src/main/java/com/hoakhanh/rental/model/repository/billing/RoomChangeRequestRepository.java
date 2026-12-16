package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.RoomChangeRequest;
import com.hoakhanh.rental.model.entity.billing.RoomChangeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomChangeRequestRepository
        extends JpaRepository<RoomChangeRequest, Long> {
    List<RoomChangeRequest> findByTenancy_Tenant_IdOrderByCreatedAtDesc(Long tenantId);
    List<RoomChangeRequest> findByTenancy_Room_Landlord_IdOrderByCreatedAtDesc(Long landlordId);
    boolean existsByTenancy_IdAndStatus(Long tenancyId, RoomChangeStatus status);
}
