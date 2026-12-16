package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.Amenity;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {

    List<Amenity> findAllByOrderByNameAsc();
    List<Amenity> findByActiveTrueOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);

}
