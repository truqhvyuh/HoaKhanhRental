package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.Contract;
import com.hoakhanh.rental.model.entity.billing.ContractStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long> {
    Optional<Contract> findByRoom_IdAndTenant_IdAndStatus(
            Long roomId, Long tenantId, ContractStatus status);
    List<Contract> findByRoom_Landlord_IdOrderByCreatedAtDesc(Long landlordId);
    List<Contract> findByTenant_IdOrderByCreatedAtDesc(Long tenantId);
}
