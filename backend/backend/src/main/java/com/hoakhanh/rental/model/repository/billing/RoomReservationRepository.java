package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.RoomReservation;
import com.hoakhanh.rental.model.entity.billing.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface RoomReservationRepository
        extends JpaRepository<RoomReservation, Long> {

    boolean existsByRoom_IdAndTenant_IdAndStatusIn(
            Long roomId, Long tenantId, List<ReservationStatus> statuses);

    List<RoomReservation> findByTenant_IdOrderByCreatedAtDesc(Long tenantId);

    List<RoomReservation> findByLandlord_IdOrderByCreatedAtDesc(Long landlordId);

    List<RoomReservation> findByStatusInAndExpiresAtBefore(
            List<ReservationStatus> statuses, OffsetDateTime expiresBefore);
}
