package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.repository.billing.MoveOutRequestRepository;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class MoveOutService {
    private final BillingAccess access;
    private final MoveOutRequestRepository requests;
    private final NotificationService notifications;

    public MoveOutService(BillingAccess access, MoveOutRequestRepository requests,
                          NotificationService notifications) {
        this.access = access;
        this.requests = requests;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<MoveOutItem> list(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return requests.findByTenancy_IdOrderByCreatedAtDesc(tenancyId).stream()
                .map(MoveOutItem::from).toList();
    }

    @Transactional
    public MoveOutItem request(Long tenancyId, MoveOutCreateRequest body, Jwt jwt) {
        User tenant = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, tenant);
        requireActive(tenancy);
        validateDate(tenancy, body.requestedDate());
        if (requests.existsByTenancy_IdAndStatusIn(tenancyId,
                List.of(MoveOutStatus.REQUESTED, MoveOutStatus.SCHEDULED))) {
            throw conflict("Đã có yêu cầu trả phòng đang mở");
        }
        MoveOutRequest request = new MoveOutRequest();
        request.setTenancy(tenancy);
        request.setRequestedBy(tenant);
        request.setRequestedDate(body.requestedDate());
        request.setNote(clean(body.note()));
        MoveOutRequest saved = requests.save(request);
        notifications.notify(tenancy.getRoom().getLandlord(), "MOVE_OUT_REQUEST",
                "Có yêu cầu trả phòng",
                tenant.getFullName() + " đăng ký trả phòng "
                        + tenancy.getRoom().getTitle() + " vào "
                        + body.requestedDate() + ".",
                "/rental-operations");
        return MoveOutItem.from(saved);
    }

    @Transactional
    public MoveOutItem schedule(Long requestId, MoveOutScheduleRequest body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        MoveOutRequest request = requests.findById(requestId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(request.getTenancy().getId(), manager);
        if (request.getStatus() != MoveOutStatus.REQUESTED
                && request.getStatus() != MoveOutStatus.SCHEDULED) {
            throw conflict("Yêu cầu trả phòng không còn chờ lên lịch");
        }
        validateDate(tenancy, body.scheduledDate());
        request.setScheduledDate(body.scheduledDate());
        request.setStatus(MoveOutStatus.SCHEDULED);
        if (body.note() != null && !body.note().isBlank()) {
            request.setNote(clean(body.note()));
        }
        MoveOutRequest saved = requests.save(request);
        notifications.notify(tenancy.getTenant(), "MOVE_OUT_SCHEDULED",
                "Đã lên lịch kiểm tra trả phòng",
                "Lịch kiểm tra phòng được thống nhất vào "
                        + body.scheduledDate() + ".",
                "/rental-operations");
        return MoveOutItem.from(saved);
    }

    @Transactional
    public MoveOutItem addAsset(Long requestId, AssetRequest body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        MoveOutRequest request = requests.findById(requestId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(request.getTenancy().getId(), manager);
        if (request.getStatus() != MoveOutStatus.SCHEDULED) {
            throw conflict("Lên lịch kiểm tra trước khi ghi nhận tình trạng tài sản");
        }
        MoveOutAsset asset = new MoveOutAsset();
        asset.setMoveOutRequest(request);
        asset.setAssetName(body.assetName().trim());
        asset.setCondition(body.condition());
        asset.setNote(clean(body.note()));
        asset.setEstimatedCharge(body.estimatedCharge());
        asset.setCheckedBy(manager);
        asset.setCheckedAt(OffsetDateTime.now());
        if (body.condition() == AssetCondition.GOOD
                && body.estimatedCharge().signum() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không thể tính phí khấu trừ cho tài sản được đánh dấu tốt");
        }
        request.getAssets().add(asset);
        requests.save(request);
        return MoveOutItem.from(request);
    }

    @Transactional
    public MoveOutItem completeInspection(Long requestId,
                                          InspectionCompleteRequest body,
                                          Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        MoveOutRequest request = requests.findById(requestId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(request.getTenancy().getId(), manager);
        if (request.getStatus() != MoveOutStatus.SCHEDULED) {
            throw conflict("Yêu cầu trả phòng chưa được lên lịch hoặc đã kiểm tra");
        }
        if (request.getScheduledDate().isAfter(LocalDate.now())) {
            throw conflict("Chưa đến ngày kiểm tra trả phòng");
        }
        request.setStatus(MoveOutStatus.INSPECTED);
        request.setInspectionNote(clean(body.note()));
        request.setInspectedBy(manager);
        request.setInspectedAt(OffsetDateTime.now());
        MoveOutRequest saved = requests.save(request);
        notifications.notify(tenancy.getTenant(), "MOVE_OUT_INSPECTED",
                "Đã hoàn tất kiểm tra tài sản",
                "Kiểm tra trả phòng đã hoàn tất cho "
                        + tenancy.getRoom().getTitle() + ".",
                "/rental-operations");
        return MoveOutItem.from(saved);
    }

    @Transactional
    public MoveOutItem cancel(Long requestId, Jwt jwt) {
        User tenant = access.currentUser(jwt);
        MoveOutRequest request = requests.findById(requestId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForTenant(request.getTenancy().getId(), tenant);
        if (request.getStatus() != MoveOutStatus.REQUESTED
                && request.getStatus() != MoveOutStatus.SCHEDULED) {
            throw conflict("Yêu cầu trả phòng không thể hủy ở trạng thái hiện tại");
        }
        request.setStatus(MoveOutStatus.CANCELLED);
        MoveOutRequest saved = requests.save(request);
        notifications.notify(tenancy.getRoom().getLandlord(), "MOVE_OUT_CANCELLED",
                "Yêu cầu trả phòng đã bị hủy",
                tenant.getFullName() + " đã hủy yêu cầu trả phòng cho "
                        + tenancy.getRoom().getTitle() + ".",
                "/rental-operations");
        return MoveOutItem.from(saved);
    }

    private void validateDate(Tenancy tenancy, LocalDate date) {
        if (date.isBefore(LocalDate.now())
                || date.isBefore(tenancy.getMoveInDate())
                || (tenancy.getContract().getEndDate() != null
                && date.isAfter(tenancy.getContract().getEndDate()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày trả phòng phải từ hôm nay đến trong thời hạn hợp đồng");
        }
    }

    private void requireActive(Tenancy tenancy) {
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Lượt thuê đã kết thúc");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
