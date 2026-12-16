package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.DisputeStatus;
import com.hoakhanh.rental.model.entity.billing.InvoiceDispute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InvoiceDisputeRepository
        extends JpaRepository<InvoiceDispute, Long> {

    boolean existsByInvoice_IdAndStatus(Long invoiceId, DisputeStatus status);

    boolean existsByInvoice_Tenancy_IdAndStatus(
            Long tenancyId, DisputeStatus status);

    List<InvoiceDispute> findByInvoice_Tenancy_IdOrderByIdDesc(Long tenancyId);

    List<InvoiceDispute> findByInvoice_IdOrderByIdDesc(Long invoiceId);

    @Query("select d.invoice.tenancy.id from InvoiceDispute d where d.id = :id")
    Optional<Long> findTenancyId(@Param("id") Long id);
}
