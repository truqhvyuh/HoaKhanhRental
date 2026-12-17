
package com.hoakhanh.rental.service.room;

import com.hoakhanh.rental.model.dto.room.UpdateRoomStatusRequest;
import com.hoakhanh.rental.model.dto.room.CreateRoomRequest;
import com.hoakhanh.rental.model.dto.room.LandlordRoomResponse;
import com.hoakhanh.rental.model.dto.room.UpdateRoomRequest;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.model.repository.room.RentalAreaRepository;
import com.hoakhanh.rental.service.account.VerificationService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.OffsetDateTime;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LandlordRoomService {

    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final RentalAreaRepository rentalAreaRepository;
    private final VerificationService verificationService;
    private final JdbcTemplate jdbc;

    public LandlordRoomService(
            RoomRepository roomRepository,
            UserRepository userRepository,
            RentalAreaRepository rentalAreaRepository,
            VerificationService verificationService,
            JdbcTemplate jdbc
    ) {
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.rentalAreaRepository = rentalAreaRepository;
        this.verificationService = verificationService;
        this.jdbc = jdbc;
    }

    private Long validateArea(Long rentalAreaId, Long landlordId) {
        if (rentalAreaId == null) {
            return null;
        }
        var area = rentalAreaRepository.findById(rentalAreaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Khu trọ không tồn tại"));
        if (!area.getLandlord().getId().equals(landlordId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Khu trọ không thuộc về bạn");
        }
        return rentalAreaId;
    }

    private void validateRoomNumber(Long areaId, String roomNumber, Long excludeRoomId) {
        if (areaId == null || roomNumber == null || roomNumber.isBlank()) return;
        Long count = jdbc.queryForObject("SELECT count(*) FROM rooms WHERE rental_area_id=? AND lower(room_number)=lower(?) AND deleted_at IS NULL AND (?::bigint IS NULL OR id<>?::bigint)", Long.class, areaId, roomNumber.trim(), excludeRoomId, excludeRoomId);
        if (count != null && count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Số phòng đã tồn tại trong khu trọ");
    }

    @Transactional
    public Long createRoom(
            CreateRoomRequest request,
            Jwt jwt
    ) {
        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token subject"
            );
        }

        User landlord = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User no longer exists"
                ));

        if (!landlord.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        if (landlord.getRole() != Role.LANDLORD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only landlords can create rooms"
            );
        }

        Room room = new Room();

        room.setLandlord(landlord);
        room.setTitle(request.title().trim());
        room.setAddress(request.address().trim());

        room.setAreaName(
                request.areaName() == null
                        ? null
                        : request.areaName().trim()
        );

        room.setDescription(
                request.description() == null
                        ? null
                        : request.description().trim()
        );

        room.setPrice(request.price());
        room.setAreaSqm(request.areaSqm());
        room.setMaxOccupants(request.maxOccupants());

        // FR-03: chua xac minh chi tao du lieu nhap.
        room.setModerationStatus(
                verificationService.isVerified(landlord.getId())
                        ? ModerationStatus.PENDING
                        : ModerationStatus.DRAFT
        );
        room.setRentalAreaId(validateArea(request.rentalAreaId(), landlord.getId()));
        validateRoomNumber(room.getRentalAreaId(), request.roomNumber(), null);
        room.setRoomNumber(request.roomNumber() == null ? null : request.roomNumber().trim());

        room.setOccupancyStatus(
                OccupancyStatus.AVAILABLE
        );

        room.setVisibilityStatus(
                VisibilityStatus.VISIBLE
        );

        Room savedRoom = roomRepository.save(room);

        return savedRoom.getId();
    }

    @Transactional
    public LandlordRoomResponse updateMyRoom(
            Long roomId,
            UpdateRoomRequest request,
            Jwt jwt
    ) {
        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token"
            );
        }

        User landlord = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        if (!landlord.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        if (landlord.getRole() != Role.LANDLORD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only landlords can edit rooms"
            );
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Room not found"
                ));

        if (room.getDeletedAt() != null ||
                !room.getLandlord().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Room not found"
            );
        }

        room.setTitle(request.title().trim());
        room.setAddress(request.address().trim());
        room.setAreaName(request.areaName());
        room.setPrice(request.price());
        room.setAreaSqm(request.areaSqm());
        room.setMaxOccupants(request.maxOccupants());
        room.setDescription(request.description());
        room.setRentalAreaId(validateArea(request.rentalAreaId(), landlord.getId()));
        validateRoomNumber(room.getRentalAreaId(), request.roomNumber(), room.getId());
        room.setRoomNumber(request.roomNumber() == null ? null : request.roomNumber().trim());
        if (room.getModerationStatus() == ModerationStatus.REMOVED) throw new ResponseStatusException(HttpStatus.CONFLICT, "Tin đã bị gỡ vi phạm, không thể khôi phục");

        // Nội dung thay đổi phải được duyệt lại.
        // Chu tro chua xac minh thi tin van o dang nhap.
        room.setModerationStatus(
                verificationService.isVerified(landlord.getId())
                        ? ModerationStatus.PENDING
                        : ModerationStatus.DRAFT);

        Room updated = roomRepository.save(room);
        return LandlordRoomResponse.from(updated);
    }


    @Transactional(readOnly = true)
    public List<LandlordRoomResponse> getMyRooms(Jwt jwt) {
        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token subject"
            );
        }

        User landlord = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User no longer exists"
                ));

        if (!landlord.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        if (landlord.getRole() != Role.LANDLORD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only landlords can view their rooms"
            );
        }

        return roomRepository
                .findByLandlord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        landlord.getId()
                )
                .stream()
                .map(LandlordRoomResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LandlordRoomResponse getMyRoomById(
            Long roomId,
            Jwt jwt
    ) {
        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token"
            );
        }

        User landlord = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        if (!landlord.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        if (landlord.getRole() != Role.LANDLORD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only landlords can view their rooms"
            );
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Room not found"
                ));

        if (room.getDeletedAt() != null ||
                !room.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Room not found"
            );
        }

        return LandlordRoomResponse.from(room);
    }

    private Room findOwnedRoom(Long roomId, Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authentication required"
            );
        }

        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid token"
            );
        }

        User landlord = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"
                ));

        if (!landlord.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Account is inactive"
            );
        }

        if (landlord.getRole() != Role.LANDLORD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Landlord access required"
            );
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Room not found"
                ));

        if (room.getDeletedAt() != null ||
                !room.getLandlord().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Room not found"
            );
        }

        return room;
    }

    @Transactional
    public LandlordRoomResponse updateRoomStatus(
            Long roomId,
            UpdateRoomStatusRequest request,
            Jwt jwt
    ) {
        Room room = findOwnedRoom(roomId, jwt);

        room.setVisibilityStatus(request.visibilityStatus());
        room.setOccupancyStatus(request.occupancyStatus());

        return LandlordRoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public void deleteMyRoom(Long roomId, Jwt jwt) {
        Room room = findOwnedRoom(roomId, jwt);

        room.setDeletedAt(OffsetDateTime.now());
        roomRepository.save(room);
    }


}
