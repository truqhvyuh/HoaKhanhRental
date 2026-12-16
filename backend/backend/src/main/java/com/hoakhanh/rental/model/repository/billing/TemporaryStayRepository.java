package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.TemporaryStay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TemporaryStayRepository extends JpaRepository<TemporaryStay, Long> {
    List<TemporaryStay> findByTenancy_IdOrderByStartDateDesc(Long tenancyId);
}
