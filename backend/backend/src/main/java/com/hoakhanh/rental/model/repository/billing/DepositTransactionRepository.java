package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.DepositTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface DepositTransactionRepository
        extends JpaRepository<DepositTransaction, Long> {

    List<DepositTransaction> findByContract_IdOrderByIdAsc(Long contractId);

    /** So coc con lai = tong ghi co - tong ghi no. */
    @Query("""
            select coalesce(sum(case when t.effect =
                     com.hoakhanh.rental.model.entity.billing.DepositEffect.CREDIT
                     then t.amount else -t.amount end), 0)
            from DepositTransaction t where t.contract.id = :contractId
            """)
    BigDecimal balance(@Param("contractId") Long contractId);

    /** Tong tien coc da thu / chuyen vao (khong tinh dieu chinh). */
    @Query("""
            select coalesce(sum(t.amount), 0) from DepositTransaction t
            where t.contract.id = :contractId and t.txType in (
                com.hoakhanh.rental.model.entity.billing.DepositTxType.RECEIPT,
                com.hoakhanh.rental.model.entity.billing.DepositTxType.TRANSFER)
            """)
    BigDecimal totalReceived(@Param("contractId") Long contractId);
}
