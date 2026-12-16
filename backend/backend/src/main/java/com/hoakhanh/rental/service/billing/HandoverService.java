package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.ConfirmRoomReceiptRequest;
import com.hoakhanh.rental.model.dto.billing.BillingDtos.HandoverReadyRequest;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.HandoverStatus;
import com.hoakhanh.rental.model.entity.billing.Tenancy;
import com.hoakhanh.rental.model.entity.billing.TenancyStatus;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

@Service
public class HandoverService {
    private final BillingAccess access;
    private final NotificationService notifications;

    public HandoverService(BillingAccess access,
                           NotificationService notifications) {
        this.access = access;
        this.notifications = notifications;
    }

    @Transactional
    public void markReady(Long tenancyId, HandoverReadyRequest request, Jwt jwt) {
        User manager = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, manager);
        requireActive(tenancy);
        if (tenancy.getHandoverStatus() == HandoverStatus.RECEIVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Phòng đã được người thuê xác nhận bàn giao");
        }
        tenancy.setHandoverStatus(HandoverStatus.READY);
        tenancy.setHandoverReadyAt(OffsetDateTime.now());
        tenancy.setHandoverConfirmedAt(null);
        tenancy.setHandoverNote(cleanNote(request.note()));
        notifications.notify(tenancy.getTenant(), "ROOM_HANDOVER_READY",
                "Phòng đã sẵn sàng bàn giao",
                "Chủ trọ đã đánh dấu phòng \"" + tenancy.getRoom().getTitle()
                        + "\" sẵn sàng để bạn nhận.",
                "/billing");
    }

    @Transactional
    public void confirmReceipt(Long tenancyId,
                               ConfirmRoomReceiptRequest request,
                               Jwt jwt) {
        User tenant = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, tenant);
        requireActive(tenancy);
        if (tenancy.getHandoverStatus() != HandoverStatus.READY
                && tenancy.getHandoverStatus() != HandoverStatus.ISSUE_REPORTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chủ trọ chưa đánh dấu phòng sẵn sàng bàn giao");
        }
        if (Boolean.TRUE.equals(request.received())) {
            tenancy.setHandoverStatus(HandoverStatus.RECEIVED);
            tenancy.setHandoverConfirmedAt(OffsetDateTime.now());
            tenancy.setHandoverNote(cleanNote(request.note()));
            notifications.notify(tenancy.getRoom().getLandlord(),
                    "ROOM_HANDOVER_RECEIVED", "Người thuê đã nhận phòng",
                    tenancy.getTenant().getFullName() + " đã xác nhận nhận phòng \""
                            + tenancy.getRoom().getTitle() + "\".",
                    "/billing");
            return;
        }
        String note = cleanNote(request.note());
        if (note == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Vui lòng mô tả vấn đề khi nhận phòng");
        }
        tenancy.setHandoverStatus(HandoverStatus.ISSUE_REPORTED);
        tenancy.setHandoverConfirmedAt(null);
        tenancy.setHandoverNote(note);
        notifications.notify(tenancy.getRoom().getLandlord(),
                "ROOM_HANDOVER_ISSUE", "Người thuê báo vấn đề khi nhận phòng",
                tenancy.getTenant().getFullName() + " đã báo vấn đề với phòng \""
                        + tenancy.getRoom().getTitle() + "\": " + note,
                "/billing");
    }

    private void requireActive(Tenancy tenancy) {
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chỉ có thể cập nhật bàn giao cho lượt thuê đang hoạt động");
        }
    }

    private String cleanNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        return note.trim();
    }
}
