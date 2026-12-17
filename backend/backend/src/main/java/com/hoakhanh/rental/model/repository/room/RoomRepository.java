
package com.hoakhanh.rental.model.repository.room;

import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface RoomRepository
        extends JpaRepository<Room, Long>,
        JpaSpecificationExecutor<Room> {

    // Danh sach phong cua chu tro
    List<Room>
    findByLandlord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(
            Long landlordId
    );

    List<Room> findByDeletedAtIsNullOrderByCreatedAtDesc();

    long countByRentalAreaIdAndDeletedAtIsNull(Long rentalAreaId);

    // Danh sach phong theo trang thai kiem duyet
    List<Room>
    findByModerationStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            ModerationStatus status
    );
}
