package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.ReservationStatus;
import com.hoakhanh.rental.model.entity.billing.RoomReservation;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.billing.RoomReservationRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ReservationService {
    private final RoomReservationRepository reservations;
    private final RoomRepository rooms;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public ReservationService(RoomReservationRepository reservations,
                              RoomRepository rooms,
                              CurrentUserService currentUser,
                              NotificationService notifications) {
        this.reservations = reservations;
        this.rooms = rooms;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    @Transactional
    public ReservationResponse create(Long roomId, CreateReservationRequest request,
                                      Jwt jwt) {
        User tenant = currentUser.requireUser(jwt);
        if (tenant.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Chỉ sinh viên mới có thể đặt giữ phòng");
        }
        Room room = rooms.findById(roomId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phòng"));
        if (room.getDeletedAt() != null
                || room.getModerationStatus() != ModerationStatus.APPROVED
                || room.getVisibilityStatus() != VisibilityStatus.VISIBLE
                || room.getOccupancyStatus() != OccupancyStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Phòng không còn đang mở để đặt giữ");
        }
        if (room.getLandlord().getId().equals(tenant.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không thể đặt giữ phòng của chính mình");
        }
        if (reservations.existsByRoom_IdAndTenant_IdAndStatusIn(
                roomId, tenant.getId(),
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bạn đã có yêu cầu giữ phòng đang hoạt động");
        }
        if (request.preferredMoveIn() != null
                && request.preferredMoveIn().isBefore(java.time.LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày dự kiến vào ở phải ở tương lai");
        }

        RoomReservation reservation = new RoomReservation();
        reservation.setRoom(room);
        reservation.setTenant(tenant);
        reservation.setLandlord(room.getLandlord());
        reservation.setDepositAmount(request.depositAmount());
        reservation.setPreferredMoveIn(request.preferredMoveIn());
        reservation.setExpiresAt(OffsetDateTime.now().plusHours(48));
        reservation.setNote(request.note());
        RoomReservation saved = reservations.save(reservation);
        notifications.notify(room.getLandlord(), "ROOM_RESERVATION",
                "Có yêu cầu giữ phòng mới",
                tenant.getFullName() + " muốn đặt giữ phòng \"" + room.getTitle() + "\".",
                "/reservations");
        return ReservationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> mine(Jwt jwt) {
        User tenant = currentUser.requireUser(jwt);
        return reservations.findByTenant_IdOrderByCreatedAtDesc(tenant.getId())
                .stream().map(ReservationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> forLandlord(Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        return reservations.findByLandlord_IdOrderByCreatedAtDesc(landlord.getId())
                .stream().map(ReservationResponse::from).toList();
    }

    @Transactional
    public ReservationResponse confirm(Long id, Jwt jwt) {
        RoomReservation reservation = ownedByLandlord(id, jwt);
        requireStatus(reservation, ReservationStatus.PENDING);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        RoomReservation saved = reservations.save(reservation);
        notifications.notify(reservation.getTenant(), "ROOM_RESERVATION",
                "Yêu cầu giữ phòng đã được xác nhận",
                "Chủ trọ đã xác nhận yêu cầu giữ phòng \"" + reservation.getRoom().getTitle() + "\".",
                "/reservations");
        return ReservationResponse.from(saved);
    }

    @Transactional
    public ReservationResponse reject(Long id, Jwt jwt) {
        RoomReservation reservation = ownedByLandlord(id, jwt);
        requireStatus(reservation, ReservationStatus.PENDING);
        reservation.setStatus(ReservationStatus.REJECTED);
        RoomReservation saved = reservations.save(reservation);
        notifications.notify(reservation.getTenant(), "ROOM_RESERVATION",
                "Yêu cầu giữ phòng bị từ chối",
                "Chủ trọ đã từ chối yêu cầu giữ phòng \"" + reservation.getRoom().getTitle() + "\".",
                "/reservations");
        return ReservationResponse.from(saved);
    }

    @Transactional
    public ReservationResponse confirmDeposit(Long id, Jwt jwt) {
        RoomReservation reservation = ownedByLandlord(id, jwt);
        requireStatus(reservation, ReservationStatus.CONFIRMED);
        if (reservation.getDepositStatus()
                == com.hoakhanh.rental.model.entity.billing.ReservationDepositStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tiền cọc đã được xác nhận");
        }
        reservation.setDepositStatus(
                com.hoakhanh.rental.model.entity.billing.ReservationDepositStatus.CONFIRMED);
        RoomReservation saved = reservations.save(reservation);
        notifications.notify(reservation.getTenant(), "ROOM_RESERVATION",
                "Tiền cọc giữ phòng đã được xác nhận",
                "Chủ trọ đã xác nhận tiền cọc phòng \"" + reservation.getRoom().getTitle() + "\".",
                "/reservations");
        return ReservationResponse.from(saved);
    }

    @Transactional
    public ReservationResponse cancel(Long id, Jwt jwt) {
        User tenant = currentUser.requireUser(jwt);
        RoomReservation reservation = reservations.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu giữ phòng"));
        if (!reservation.getTenant().getId().equals(tenant.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu giữ phòng thuộc về tài khoản khác");
        }
        if (reservation.getStatus() == ReservationStatus.CANCELLED
                || reservation.getStatus() == ReservationStatus.EXPIRED
                || reservation.getStatus() == ReservationStatus.CONVERTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu giữ phòng đã kết thúc");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        RoomReservation saved = reservations.save(reservation);
        notifications.notify(reservation.getLandlord(), "ROOM_RESERVATION",
                "Yêu cầu giữ phòng đã bị hủy",
                tenant.getFullName() + " đã hủy yêu cầu giữ phòng \"" +
                        reservation.getRoom().getTitle() + "\".",
                "/reservations");
        return ReservationResponse.from(saved);
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void processExpired() {
        List<RoomReservation> expired = reservations.findByStatusInAndExpiresAtBefore(
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED),
                OffsetDateTime.now());
        for (RoomReservation reservation : expired) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservations.save(reservation);
        }
    }

    public User requireCurrentUser(Jwt jwt) {
        return currentUser.requireUser(jwt);
    }

    public RoomReservation requireOwnedReservation(Long id, Jwt jwt) {
        return ownedByLandlord(id, jwt);
    }

    private RoomReservation ownedByLandlord(Long id, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RoomReservation reservation = reservations.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu giữ phòng"));
        if (!reservation.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu giữ phòng thuộc về chủ trọ khác");
        }
        return reservation;
    }

    private void requireStatus(RoomReservation reservation, ReservationStatus status) {
        if (reservation.getExpiresAt().isBefore(OffsetDateTime.now())
                && reservation.getStatus() != ReservationStatus.EXPIRED) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservations.save(reservation);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu giữ phòng đã hết hạn");
        }
        if (reservation.getStatus() != status) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Trạng thái yêu cầu giữ phòng không phù hợp");
        }
    }
}
