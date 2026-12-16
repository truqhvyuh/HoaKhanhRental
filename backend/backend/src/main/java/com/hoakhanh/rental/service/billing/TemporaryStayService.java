package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.repository.billing.TemporaryStayRepository;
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
public class TemporaryStayService {
    private final BillingAccess access;
    private final TemporaryStayRepository stays;
    private final NotificationService notifications;

    public TemporaryStayService(BillingAccess access,
                                TemporaryStayRepository stays,
                                NotificationService notifications) {
        this.access = access;
        this.stays = stays;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<TemporaryStayItem> list(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return stays.findByTenancy_IdOrderByStartDateDesc(tenancyId).stream()
                .map(TemporaryStayItem::from).toList();
    }

    @Transactional
    public TemporaryStayItem register(Long tenancyId,
                                      TemporaryStayRequest body, Jwt jwt) {
        User tenant = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, tenant);
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Lượt thuê đã kết thúc");
        }
        LocalDate today = LocalDate.now();
        if (body.startDate().isBefore(today)
                || body.endDate().isBefore(body.startDate())
                || body.startDate().isBefore(tenancy.getMoveInDate())
                || (tenancy.getContract().getEndDate() != null
                && body.endDate().isAfter(tenancy.getContract().getEndDate()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Thời gian lưu trú không hợp lệ");
        }
        TemporaryStay stay = new TemporaryStay();
        stay.setTenancy(tenancy);
        stay.setRegisteredBy(tenant);
        stay.setGuestName(body.guestName().trim());
        stay.setGuestPhone(clean(body.guestPhone()));
        stay.setStartDate(body.startDate());
        stay.setEndDate(body.endDate());
        stay.setPurpose(clean(body.purpose()));
        TemporaryStay saved = stays.save(stay);
        notifications.notify(tenancy.getRoom().getLandlord(), "TEMPORARY_STAY",
                "Có đăng ký lưu trú tạm thời",
                tenant.getFullName() + " đăng ký khách " + body.guestName().trim()
                        + " lưu trú từ " + body.startDate() + " đến "
                        + body.endDate() + ".",
                "/rental-operations");
        return TemporaryStayItem.from(saved);
    }

    @Transactional
    public TemporaryStayItem decide(Long stayId,
                                    TemporaryStayDecision body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        TemporaryStay stay = stays.findById(stayId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(stay.getTenancy().getId(), manager);
        if (stay.getStatus() != TemporaryStayStatus.PENDING) {
            throw conflict("Đăng ký lưu trú đã được xử lý");
        }
        stay.setStatus(Boolean.TRUE.equals(body.approve())
                ? TemporaryStayStatus.APPROVED : TemporaryStayStatus.REJECTED);
        stay.setDecisionNote(clean(body.note()));
        stay.setDecidedBy(manager);
        stay.setDecidedAt(OffsetDateTime.now());
        TemporaryStay saved = stays.save(stay);
        notifications.notify(tenancy.getTenant(), "TEMPORARY_STAY",
                Boolean.TRUE.equals(body.approve())
                        ? "Đăng ký lưu trú đã được duyệt"
                        : "Đăng ký lưu trú bị từ chối",
                "Đăng ký lưu trú của " + stay.getGuestName()
                        + (Boolean.TRUE.equals(body.approve())
                        ? " đã được duyệt." : " chưa được chấp thuận.")
                        + noteSuffix(body.note()),
                "/rental-operations");
        return TemporaryStayItem.from(saved);
    }

    @Transactional
    public TemporaryStayItem complete(Long stayId, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        TemporaryStay stay = stays.findById(stayId)
                .orElseThrow(access::notFound);
        access.lockForManager(stay.getTenancy().getId(), manager);
        if (stay.getStatus() != TemporaryStayStatus.APPROVED
                || stay.getEndDate().isAfter(LocalDate.now())) {
            throw conflict("Chỉ có thể hoàn tất lưu trú đã duyệt sau ngày kết thúc");
        }
        stay.setStatus(TemporaryStayStatus.COMPLETED);
        stay.setDecidedBy(manager);
        stay.setDecidedAt(OffsetDateTime.now());
        return TemporaryStayItem.from(stays.save(stay));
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
