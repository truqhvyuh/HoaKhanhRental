package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.AreaServicePrice;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AreaServicePriceRepository extends JpaRepository<AreaServicePrice, Long> {

    List<AreaServicePrice> findByService_IdOrderByEffectiveFromDesc(Long serviceId);

}
