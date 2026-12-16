package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.RentalArea;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RentalAreaRepository extends JpaRepository<RentalArea, Long> {

    List<RentalArea> findByLandlord_IdOrderByCreatedAtDesc(Long landlordId);

}
