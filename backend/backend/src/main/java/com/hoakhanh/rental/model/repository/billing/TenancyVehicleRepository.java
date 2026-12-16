package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.TenancyVehicle;
import com.hoakhanh.rental.model.entity.billing.VehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenancyVehicleRepository extends JpaRepository<TenancyVehicle, Long> {
    List<TenancyVehicle> findByTenancy_IdOrderByCreatedAtDesc(Long tenancyId);
    List<TenancyVehicle> findByTenancy_IdAndStatus(Long tenancyId, VehicleStatus status);
    boolean existsByTenancy_IdAndLicensePlateIgnoreCaseAndStatusNot(
            Long tenancyId, String licensePlate, VehicleStatus status);
}
