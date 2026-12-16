package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.TenancyIncident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenancyIncidentRepository extends JpaRepository<TenancyIncident, Long> {
    List<TenancyIncident> findByTenancy_IdOrderByCreatedAtDesc(Long tenancyId);
    List<TenancyIncident> findByTenancy_Room_Landlord_IdOrderByCreatedAtDesc(Long landlordId);
}
