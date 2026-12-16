package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByInvoice_IdOrderByIdAsc(Long invoiceId);

    /** So du nop thua chua duoc su dung cua mot luot thue. */
    @Query("""
            select coalesce(sum(p.overpaidAmount), 0)
                 - coalesce(sum(case when p.paymentType =
                     com.hoakhanh.rental.model.entity.billing.PaymentType.CREDIT_ALLOCATION
                     then p.amount else 0 end), 0)
            from Payment p where p.invoice.tenancy.id = :tenancyId
            """)
    BigDecimal creditBalance(@Param("tenancyId") Long tenancyId);
}
