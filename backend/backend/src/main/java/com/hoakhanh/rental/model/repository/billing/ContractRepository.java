package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.Contract;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractRepository extends JpaRepository<Contract, Long> {
}
