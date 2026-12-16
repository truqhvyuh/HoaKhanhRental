package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.RoomAmenity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RoomAmenityRepository extends JpaRepository<RoomAmenity, RoomAmenity.Key> {
    List<RoomAmenity> findByRoomId(Long roomId);
    List<RoomAmenity> findByAmenityId(Long amenityId);
    void deleteByRoomId(Long roomId);
    boolean existsByAmenityId(Long amenityId);
}
