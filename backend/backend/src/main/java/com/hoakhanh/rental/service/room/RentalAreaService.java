package com.hoakhanh.rental.service.room;

import com.hoakhanh.rental.model.dto.room.AreaDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.RentalArea;
import com.hoakhanh.rental.model.repository.room.RentalAreaRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RentalAreaService {

    private final RentalAreaRepository areaRepository;
    private final RoomRepository roomRepository;
    private final CurrentUserService currentUser;

    public RentalAreaService(RentalAreaRepository areaRepository,
                             RoomRepository roomRepository,
                             CurrentUserService currentUser) {
        this.areaRepository = areaRepository;
        this.roomRepository = roomRepository;
        this.currentUser = currentUser;
    }

    private AreaDtos.Item toItem(RentalArea a) {
        return new AreaDtos.Item(a.getId(), a.getLandlord().getId(),
                a.getName(), a.getAddress(), a.getRules(), a.getViewingHours(),
                a.getStatus(), roomRepository.countByRentalAreaIdAndDeletedAtIsNull(a.getId()),
                a.getLatitude(), a.getLongitude());
    }

    public RentalArea requireOwnedArea(Long areaId, User landlord) {
        RentalArea area = areaRepository.findById(areaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy khu trọ"));
        if (!area.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy khu trọ");
        }
        return area;
    }

    @Transactional(readOnly = true)
    public List<AreaDtos.Item> myAreas(Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        return areaRepository.findByLandlord_IdOrderByCreatedAtDesc(landlord.getId())
                .stream().map(this::toItem).toList();
    }

    @Transactional
    public AreaDtos.Item create(AreaDtos.SaveRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RentalArea area = new RentalArea();
        area.setLandlord(landlord);
        apply(area, request);
        area.setStatus("ACTIVE");
        return toItem(areaRepository.save(area));
    }

    @Transactional
    public AreaDtos.Item update(Long id, AreaDtos.SaveRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RentalArea area = requireOwnedArea(id, landlord);
        apply(area, request);
        return toItem(areaRepository.save(area));
    }

    private void apply(RentalArea area, AreaDtos.SaveRequest request) {
        area.setName(request.name().trim());
        area.setAddress(request.address().trim());
        area.setRules(request.rules());
        area.setViewingHours(request.viewingHours());
        area.setLatitude(request.latitude());
        area.setLongitude(request.longitude());
    }

    @Transactional
    public AreaDtos.Item setStatus(Long id, boolean active, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RentalArea area = requireOwnedArea(id, landlord);
        // Khu da co phong chi ngung hoat dong, khong xoa.
        area.setStatus(active ? "ACTIVE" : "INACTIVE");
        return toItem(areaRepository.save(area));
    }

    @Transactional
    public void delete(Long id, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RentalArea area = requireOwnedArea(id, landlord);
        if (roomRepository.countByRentalAreaIdAndDeletedAtIsNull(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Khu trọ đã có phòng, chỉ có thể chuyển sang ngừng hoạt động");
        }
        areaRepository.delete(area);
    }
}
