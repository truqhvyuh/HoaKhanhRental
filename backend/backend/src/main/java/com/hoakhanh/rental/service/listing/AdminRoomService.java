
package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.AdminRoomResponse;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import java.time.OffsetDateTime;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AdminRoomService {

    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;

    public AdminRoomService(
            RoomRepository roomRepository,
            UserRepository userRepository,
            NotificationService notifications
    ) {
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    private void requireAdmin(Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin access required"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<AdminRoomResponse> getPendingRooms(Jwt jwt) {
        requireAdmin(jwt);

        return roomRepository
                .findByModerationStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
                        ModerationStatus.PENDING
                )
                .stream()
                .map(AdminRoomResponse::from)
                .toList();
    }

    @Transactional
    public AdminRoomResponse approveRoom(Long roomId, Jwt jwt) {
        requireAdmin(jwt);

        Room room = getPendingRoom(roomId);
        if (room.getOccupancyStatus() != OccupancyStatus.AVAILABLE || room.getRemovedAt() != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Phòng chưa khả dụng để công khai");
        room.setModerationStatus(ModerationStatus.APPROVED);
        room.setVisibilityStatus(VisibilityStatus.VISIBLE);
        room.setListingExpiresAt(OffsetDateTime.now().plusDays(30));
        Room saved = roomRepository.save(room);
        notifications.notify(saved.getLandlord(), "LISTING_APPROVED",
                "Tin đăng đã được duyệt",
                "Tin \"" + saved.getTitle() + "\" đã được duyệt và hiển thị công khai.",
                "/landlord/rooms/" + saved.getId());
        return AdminRoomResponse.from(saved);
    }

    @Transactional
    public AdminRoomResponse rejectRoom(Long roomId, Jwt jwt) {
        requireAdmin(jwt);

        Room room = getPendingRoom(roomId);
        room.setModerationStatus(ModerationStatus.REJECTED);
        Room saved = roomRepository.save(room);
        notifications.notify(saved.getLandlord(), "LISTING_REJECTED",
                "Tin đăng bị từ chối",
                "Tin \"" + saved.getTitle() + "\" chưa được duyệt. "
                        + "Hãy kiểm tra lại thông tin và ảnh phòng.",
                "/landlord/rooms/" + saved.getId());
        return AdminRoomResponse.from(saved);
    }

    private Room getPendingRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Room not found"
                ));

        if (room.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Room not found"
            );
        }

        if (room.getModerationStatus() != ModerationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Room is no longer pending"
            );
        }

        return room;
    }
}
