package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.Tenancy;
import com.hoakhanh.rental.model.entity.billing.TenancyStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TenancyRepository extends JpaRepository<Tenancy, Long> {

    /** Khoa dong luot thue de tuan tu hoa moi thao tac ghi tien. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tenancy t where t.id = :id")
    Optional<Tenancy> findByIdForUpdate(@Param("id") Long id);

    @Query("select t.id from Tenancy t where t.contract.id = :contractId")
    Optional<Long> findIdByContractId(@Param("contractId") Long contractId);

    boolean existsByRoom_IdAndStatusAndIdNot(
            Long roomId, TenancyStatus status, Long id);

    List<Tenancy> findByRoom_Landlord_IdOrderByIdDesc(Long landlordId);

    List<Tenancy> findByTenant_IdOrderByIdDesc(Long tenantId);

    boolean existsByRoom_IdAndStatus(Long roomId, TenancyStatus status);
}
