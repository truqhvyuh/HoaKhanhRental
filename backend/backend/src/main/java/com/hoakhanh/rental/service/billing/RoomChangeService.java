package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.billing.RoomChangeRequestRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class RoomChangeService {
    private final BillingAccess access;
    private final TenancyRepository tenancies;
    private final RoomRepository rooms;
    private final RoomChangeRequestRepository requests;
    private final NotificationService notifications;

    public RoomChangeService(BillingAccess access, TenancyRepository tenancies,
                             RoomRepository rooms,
                             RoomChangeRequestRepository requests,
                             NotificationService notifications) {
        this.access = access;
        this.tenancies = tenancies;
        this.rooms = rooms;
        this.requests = requests;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<RoomOption> availableRooms(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.readable(tenancyId, user);
        return rooms.findByLandlord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        tenancy.getRoom().getLandlord().getId()).stream()
                .filter(room -> !room.getId().equals(tenancy.getRoom().getId()))
                .filter(room -> room.getOccupancyStatus() == OccupancyStatus.AVAILABLE)
                .filter(room -> room.getMaxOccupants() >= tenancy.getOccupantCount())
                .filter(room -> room.getVisibilityStatus() == VisibilityStatus.VISIBLE)
                .map(room -> new RoomOption(
                        room.getId(), room.getTitle(), room.getAddress()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomChangeItem> mine(Jwt jwt) {
        User user = access.currentUser(jwt);
        List<RoomChangeRequest> result = user.getRole() == Role.ADMIN
                ? requests.findAll()
                : user.getRole() == Role.LANDLORD
                ? requests.findByTenancy_Room_Landlord_IdOrderByCreatedAtDesc(user.getId())
                : requests.findByTenancy_Tenant_IdOrderByCreatedAtDesc(user.getId());
        return result.stream().map(RoomChangeItem::from).toList();
    }

    @Transactional
    public RoomChangeItem create(Long tenancyId, CreateRoomChangeRequest body,
                                 Jwt jwt) {
        User tenant = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, tenant);
        requireActive(tenancy);
        if (requests.existsByTenancy_IdAndStatus(
                tenancyId, RoomChangeStatus.PENDING)) {
            throw conflict("Đã có yêu cầu đổi phòng đang chờ xử lý");
        }
        Room target = rooms.findByIdForUpdate(body.targetRoomId())
                .orElseThrow(access::notFound);
        if (target.getDeletedAt() != null
                || target.getVisibilityStatus() != VisibilityStatus.VISIBLE
                || target.getOccupancyStatus() != OccupancyStatus.AVAILABLE
                || target.getMaxOccupants() < tenancy.getOccupantCount()
                || tenancies.existsByRoom_IdAndStatus(
                target.getId(), TenancyStatus.ACTIVE)
                || !target.getLandlord().getId()
                .equals(tenancy.getRoom().getLandlord().getId())) {
            throw conflict("Phòng được chọn không còn khả dụng");
        }
        RoomChangeRequest request = new RoomChangeRequest();
        request.setTenancy(tenancy);
        request.setRequestedBy(tenant);
        request.setFromRoom(tenancy.getRoom());
        request.setTargetRoom(target);
        request.setReason(clean(body.reason()));
        RoomChangeRequest saved = requests.save(request);
        notifications.notify(tenancy.getRoom().getLandlord(), "ROOM_CHANGE",
                "Có yêu cầu đổi phòng",
                tenant.getFullName() + " đề nghị chuyển từ phòng \""
                        + tenancy.getRoom().getTitle() + "\" sang \""
                        + target.getTitle() + "\".",
                "/rental-operations");
        return RoomChangeItem.from(saved);
    }

    @Transactional
    public RoomChangeItem decide(Long requestId, RoomChangeDecision body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        RoomChangeRequest request = requests.findById(requestId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(request.getTenancy().getId(), manager);
        if (request.getStatus() != RoomChangeStatus.PENDING) {
            throw conflict("Yêu cầu đổi phòng đã được xử lý");
        }
        if (Boolean.TRUE.equals(body.approve())) {
            Room target = rooms.findByIdForUpdate(request.getTargetRoom().getId())
                    .orElseThrow(access::notFound);
            if (target.getDeletedAt() != null
                    || target.getOccupancyStatus() != OccupancyStatus.AVAILABLE
                    || target.getVisibilityStatus() != VisibilityStatus.VISIBLE
                    || target.getMaxOccupants() < tenancy.getOccupantCount()
                    || !target.getLandlord().getId()
                    .equals(tenancy.getRoom().getLandlord().getId())
                    || tenancies.existsByRoom_IdAndStatus(
                    target.getId(), TenancyStatus.ACTIVE)) {
                throw conflict("Phòng đích không còn khả dụng");
            }
            Room previous = tenancy.getRoom();
            rooms.findByIdForUpdate(previous.getId()).orElseThrow(access::notFound);
            request.setPreviousMonthlyRent(tenancy.getContract().getMonthlyRent());
            request.setNewMonthlyRent(target.getPrice());
            if (!tenancies.existsByRoom_IdAndStatusAndIdNot(previous.getId(),
                    TenancyStatus.ACTIVE, tenancy.getId())) {
                previous.setOccupancyStatus(OccupancyStatus.AVAILABLE);
            }
            target.setOccupancyStatus(OccupancyStatus.RENTED);
            tenancy.setRoom(target);
            tenancy.getContract().setRoom(target);
            tenancy.getContract().setMonthlyRent(target.getPrice());
            rooms.save(previous);
            rooms.save(target);
            request.setStatus(RoomChangeStatus.APPROVED);
        } else {
            request.setStatus(RoomChangeStatus.REJECTED);
        }
        request.setResolutionNote(clean(body.note()));
        request.setResolvedBy(manager);
        request.setResolvedAt(OffsetDateTime.now());
        RoomChangeRequest saved = requests.save(request);
        notifications.notify(tenancy.getTenant(), "ROOM_CHANGE",
                Boolean.TRUE.equals(body.approve())
                        ? "Yêu cầu đổi phòng đã được duyệt"
                        : "Yêu cầu đổi phòng đã bị từ chối",
                Boolean.TRUE.equals(body.approve())
                        ? "Bạn đã được chuyển sang phòng \""
                                + request.getTargetRoom().getTitle()
                                + "\". Tiền thuê mới: "
                                + request.getNewMonthlyRent().toPlainString() + " đ/tháng."
                        : "Yêu cầu đổi phòng của bạn không được chấp thuận."
                                + noteSuffix(body.note()),
                "/rental-operations");
        return RoomChangeItem.from(saved);
    }

    private void requireActive(Tenancy tenancy) {
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Chỉ lượt thuê đang hoạt động mới có thể đổi phòng");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String noteSuffix(String note) {
        return note == null || note.isBlank() ? "" : " Ghi chú: " + note.trim();
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
