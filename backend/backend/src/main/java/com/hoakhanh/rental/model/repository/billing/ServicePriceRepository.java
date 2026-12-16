package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.ServicePrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicePriceRepository extends JpaRepository<ServicePrice, Long> {

    List<ServicePrice> findByLandlord_IdAndCodeOrderByEffectiveFromDesc(
            Long landlordId, String code);

    List<ServicePrice> findByLandlord_IdAndMandatoryTrueOrderByEffectiveFromDesc(
            Long landlordId);
}
