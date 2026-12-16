package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.EngagementDtos;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.listing.FavoriteRoom;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.listing.FavoriteRoomRepository;
import com.hoakhanh.rental.model.repository.listing.RoomPhotoRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FavoriteRoomService {

    private final FavoriteRoomRepository repository;
    private final RoomRepository roomRepository;
    private final RoomPhotoRepository photoRepository;
    private final CurrentUserService currentUser;

    public FavoriteRoomService(FavoriteRoomRepository repository,
                               RoomRepository roomRepository,
                               RoomPhotoRepository photoRepository,
                               CurrentUserService currentUser) {
        this.repository = repository;
        this.roomRepository = roomRepository;
        this.photoRepository = photoRepository;
        this.currentUser = currentUser;
    }

    private Room requireRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy phòng trọ"));
        if (room.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy phòng trọ");
        }
        return room;
    }

    private EngagementDtos.FavoriteItem toItem(FavoriteRoom f) {
        Room r = f.getRoom();
        String photoUrl = photoRepository.findByRoom_IdOrderByIdAsc(r.getId())
                .stream().findFirst()
                .map(p -> "/uploads/rooms/" + p.getFilename())
                .orElse(null);
        return new EngagementDtos.FavoriteItem(
                r.getId(), r.getTitle(), r.getAddress(), r.getAreaName(),
                r.getPrice(), r.getAreaSqm(), r.getMaxOccupants(),
                r.getModerationStatus().name(), r.getOccupancyStatus().name(),
                r.getVisibilityStatus().name(), photoUrl, f.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.FavoriteItem> myFavorites(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return repository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .filter(f -> f.getRoom().getDeletedAt() == null)
                .map(this::toItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> myFavoriteRoomIds(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return repository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream().map(f -> f.getRoom().getId()).toList();
    }

    @Transactional
    public EngagementDtos.FavoriteState add(Long roomId, Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        Room room = requireRoom(roomId);
        if (repository.existsByUser_IdAndRoom_Id(user.getId(), roomId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Phòng này đã có trong danh sách đã lưu");
        }
        repository.save(new FavoriteRoom(user, room));
        return new EngagementDtos.FavoriteState(roomId, true);
    }

    @Transactional
    public EngagementDtos.FavoriteState remove(Long roomId, Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        FavoriteRoom favorite = repository
                .findByUser_IdAndRoom_Id(user.getId(), roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Phòng này chưa được lưu"));
        repository.delete(favorite);
        return new EngagementDtos.FavoriteState(roomId, false);
    }
}
