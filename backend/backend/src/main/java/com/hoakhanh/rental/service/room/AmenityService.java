package com.hoakhanh.rental.service.room;

import com.hoakhanh.rental.model.dto.room.AmenityDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Amenity;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.RoomAmenity;
import com.hoakhanh.rental.model.repository.room.AmenityRepository;
import com.hoakhanh.rental.model.repository.room.RoomAmenityRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AmenityService {

    private final AmenityRepository amenityRepository;
    private final RoomAmenityRepository roomAmenityRepository;
    private final RoomRepository roomRepository;
    private final CurrentUserService currentUser;

    public AmenityService(AmenityRepository amenityRepository,
                          RoomAmenityRepository roomAmenityRepository,
                          RoomRepository roomRepository,
                          CurrentUserService currentUser) {
        this.amenityRepository = amenityRepository;
        this.roomAmenityRepository = roomAmenityRepository;
        this.roomRepository = roomRepository;
        this.currentUser = currentUser;
    }

    private AmenityDtos.Item toItem(Amenity a) {
        return new AmenityDtos.Item(a.getId(), a.getName(), a.getDescription(),
                a.isActive(), roomAmenityRepository.existsByAmenityId(a.getId()));
    }

    @Transactional(readOnly = true)
    public List<AmenityDtos.Item> catalog(boolean onlyActive) {
        List<Amenity> list = onlyActive
                ? amenityRepository.findByActiveTrueOrderByNameAsc()
                : amenityRepository.findAllByOrderByNameAsc();
        return list.stream().map(this::toItem).toList();
    }

    @Transactional(readOnly = true)
    public List<AmenityDtos.Item> adminCatalog(Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        return catalog(false);
    }

    @Transactional
    public AmenityDtos.Item create(AmenityDtos.SaveRequest request, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        if (amenityRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tiện nghi đã tồn tại trong danh mục");
        }
        Amenity a = new Amenity();
        a.setName(request.name().trim());
        a.setDescription(request.description());
        a.setActive(true);
        return toItem(amenityRepository.save(a));
    }

    @Transactional
    public AmenityDtos.Item update(Long id, AmenityDtos.SaveRequest request, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        Amenity a = amenityRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tiện nghi"));
        a.setName(request.name().trim());
        a.setDescription(request.description());
        return toItem(amenityRepository.save(a));
    }

    @Transactional
    public AmenityDtos.Item setActive(Long id, boolean active, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        Amenity a = amenityRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tiện nghi"));
        // Tien nghi da dung chi ngung dung, khong xoa.
        a.setActive(active);
        return toItem(amenityRepository.save(a));
    }

    @Transactional
    public void delete(Long id, Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        Amenity a = amenityRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tiện nghi"));
        if (roomAmenityRepository.existsByAmenityId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tiện nghi đã được gán cho phòng, chỉ có thể ngừng dùng");
        }
        amenityRepository.delete(a);
    }

    private Room requireOwnedRoom(Long roomId, User landlord) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy phòng"));
        if (room.getDeletedAt() != null
                || !room.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy phòng");
        }
        return room;
    }

    @Transactional(readOnly = true)
    public List<AmenityDtos.Item> roomAmenities(Long roomId) {
        List<Long> ids = roomAmenityRepository.findByRoomId(roomId)
                .stream().map(RoomAmenity::getAmenityId).toList();
        return amenityRepository.findAllById(ids).stream().map(this::toItem).toList();
    }

    @Transactional
    public List<AmenityDtos.Item> assign(Long roomId,
                                         AmenityDtos.AssignRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        Room room = requireOwnedRoom(roomId, landlord);
        List<Amenity> amenities = amenityRepository.findAllById(request.amenityIds());
        if (amenities.size() != request.amenityIds().stream().distinct().count()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Có tiện nghi không tồn tại trong danh mục");
        }
        for (Amenity a : amenities) {
            if (!a.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Tiện nghi " + a.getName() + " đã ngừng dùng");
            }
        }
        roomAmenityRepository.deleteByRoomId(roomId);
        roomAmenityRepository.flush();
        for (Amenity a : amenities) {
            roomAmenityRepository.save(new RoomAmenity(roomId, a.getId()));
        }
        // Sua tien nghi cua tin dang hien thi thi phai duyet lai.
        if (room.getModerationStatus() == ModerationStatus.APPROVED) {
            room.setModerationStatus(ModerationStatus.PENDING);
            roomRepository.save(room);
        }
        return roomAmenities(roomId);
    }
}
