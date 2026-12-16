package com.hoakhanh.rental.repository;

import com.hoakhanh.rental.entity.Invoice;
import com.hoakhanh.rental.entity.InvoiceStatus;
import com.hoakhanh.rental.entity.InvoiceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByTenancy_IdOrderByIdDesc(Long tenancyId);

    List<Invoice> findByTenancy_IdAndStatusInOrderByIdAsc(
            Long tenancyId, Collection<InvoiceStatus> statuses);

    boolean existsByTenancy_IdAndStatus(Long tenancyId, InvoiceStatus status);

    Optional<Invoice> findFirstByTenancy_IdAndInvoiceTypeAndPeriodMonthAndStatusNot(
            Long tenancyId, InvoiceType type, LocalDate periodMonth,
            InvoiceStatus status);

    @Query("select i.tenancy.id from Invoice i where i.id = :id")
    Optional<Long> findTenancyId(@Param("id") Long id);
}
