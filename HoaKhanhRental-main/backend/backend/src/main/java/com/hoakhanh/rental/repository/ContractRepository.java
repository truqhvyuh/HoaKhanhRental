package com.hoakhanh.rental.repository;

import com.hoakhanh.rental.entity.Contract;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractRepository extends JpaRepository<Contract, Long> {
}
