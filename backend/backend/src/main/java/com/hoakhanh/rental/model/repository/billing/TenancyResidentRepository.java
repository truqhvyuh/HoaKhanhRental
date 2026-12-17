package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.TenancyResident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenancyResidentRepository extends JpaRepository<TenancyResident, Long> {
    List<TenancyResident> findByTenancy_IdOrderById(Long tenancyId);
    long countByTenancy_IdAndActiveTrue(Long tenancyId);
}
