package com.hoakhanh.rental.repository;

import com.hoakhanh.rental.entity.DepositTransaction;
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
                     com.hoakhanh.rental.entity.DepositEffect.CREDIT
                     then t.amount else -t.amount end), 0)
            from DepositTransaction t where t.contract.id = :contractId
            """)
    BigDecimal balance(@Param("contractId") Long contractId);

    /** Tong tien coc da thu / chuyen vao (khong tinh dieu chinh). */
    @Query("""
            select coalesce(sum(t.amount), 0) from DepositTransaction t
            where t.contract.id = :contractId and t.txType in (
                com.hoakhanh.rental.entity.DepositTxType.RECEIPT,
                com.hoakhanh.rental.entity.DepositTxType.TRANSFER)
            """)
    BigDecimal totalReceived(@Param("contractId") Long contractId);
}
