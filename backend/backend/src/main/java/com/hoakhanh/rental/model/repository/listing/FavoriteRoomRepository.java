package com.hoakhanh.rental.model.repository.listing;

import com.hoakhanh.rental.model.entity.listing.FavoriteRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRoomRepository
        extends JpaRepository<FavoriteRoom, Long> {

    List<FavoriteRoom> findByUser_IdOrderByCreatedAtDesc(Long userId);

    boolean existsByUser_IdAndRoom_Id(Long userId, Long roomId);

    Optional<FavoriteRoom> findByUser_IdAndRoom_Id(Long userId, Long roomId);
}
