package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.MeterReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {

    Optional<MeterReading> findByTenancy_IdAndPeriodMonth(
            Long tenancyId, LocalDate periodMonth);

    List<MeterReading> findByTenancy_IdOrderByPeriodMonthDesc(Long tenancyId);

    Optional<MeterReading> findFirstByTenancy_IdAndPeriodMonthLessThanOrderByPeriodMonthDesc(
            Long tenancyId, LocalDate periodMonth);

    boolean existsByTenancy_IdAndPeriodMonthGreaterThan(
            Long tenancyId, LocalDate periodMonth);

    boolean existsByTenancy_IdAndStatus(
            Long tenancyId, com.hoakhanh.rental.model.entity.billing.ReadingStatus status);

    @Query("select r.tenancy.id from MeterReading r where r.id = :id")
    Optional<Long> findTenancyId(@Param("id") Long id);
}
