package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.AreaService;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AreaServiceRepository extends JpaRepository<AreaService, Long> {

    List<AreaService> findByRentalArea_IdOrderByNameAsc(Long rentalAreaId);

}
