package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.EngagementDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.listing.ContactRequest;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.listing.ContactRequestRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ContactRequestService {

    private final ContactRequestRepository repository;
    private final RoomRepository roomRepository;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public ContactRequestService(ContactRequestRepository repository,
                                 RoomRepository roomRepository,
                                 CurrentUserService currentUser,
                                 NotificationService notifications) {
        this.repository = repository;
        this.roomRepository = roomRepository;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    private EngagementDtos.ContactItem toItem(ContactRequest c) {
        return new EngagementDtos.ContactItem(
                c.getId(), c.getRoom().getId(), c.getRoom().getTitle(),
                c.getSender().getId(), c.getSender().getFullName(),
                c.getSender().getEmail(),
                c.getLandlord().getId(), c.getLandlord().getFullName(),
                c.getMessage(), c.getPreferredTime(), c.getStatus(),
                c.getHandledAt(), c.getCreatedAt());
    }

    @Transactional
    public EngagementDtos.ContactItem create(
            Long roomId, EngagementDtos.ContactCreateRequest request, Jwt jwt) {
        User sender = currentUser.requireUser(jwt);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy phòng trọ"));
        if (room.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy phòng trọ");
        }
        if (room.getLandlord().getId().equals(sender.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không thể gửi yêu cầu liên hệ cho phòng của chính mình");
        }
        if (repository.existsBySender_IdAndRoom_IdAndStatus(
                sender.getId(), roomId, "PENDING")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bạn đã gửi yêu cầu cho phòng này và đang chờ chủ trọ phản hồi");
        }
        ContactRequest c = new ContactRequest();
        c.setRoom(room);
        c.setSender(sender);
        c.setMessage(request.message().trim());
        if (request.preferredTime() != null) {
            validateFutureTime(request.preferredTime());
        }
        c.setPreferredTime(request.preferredTime());
        c.setStatus("PENDING");
        ContactRequest saved = repository.save(c);
        notifications.notify(room.getLandlord(), "CONTACT_REQUEST",
                "Có yêu cầu liên hệ mới",
                sender.getFullName() + " muốn liên hệ về phòng \""
                        + room.getTitle() + "\".",
                "/landlord/contact-requests");
        return toItem(saved);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ContactItem> sentByMe(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return repository.findBySender_IdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toItem).toList();
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ContactItem> receivedByLandlord(Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        return repository.findByRoom_Landlord_IdOrderByCreatedAtDesc(landlord.getId())
                .stream().map(this::toItem).toList();
    }

    @Transactional
    public EngagementDtos.ContactItem handle(
            Long id, EngagementDtos.ContactHandleRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        ContactRequest c = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu liên hệ"));
        if (!c.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu này thuộc về chủ trọ khác");
        }
        String status = request.status() == null
                ? "" : request.status().trim().toUpperCase();
        if (!status.equals("CONTACTED")
                && !status.equals("ACCEPTED")
                && !status.equals("RESCHEDULED")
                && !status.equals("CANCELLED")
                && !status.equals("RESOLVED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Trạng thái xử lý không hợp lệ");
        }
        if (Set.of("CANCELLED", "RESOLVED").contains(c.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu xem phòng đã kết thúc");
        }
        if (status.equals("ACCEPTED") && c.getPreferredTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Yêu cầu chưa có thời gian xem phòng");
        }
        if (status.equals("RESCHEDULED")) {
            if (request.preferredTime() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Vui lòng chọn thời gian xem phòng mới");
            }
            validateFutureTime(request.preferredTime());
            c.setPreferredTime(request.preferredTime());
        }
        c.setStatus(status);
        c.setHandledAt(OffsetDateTime.now());
        ContactRequest saved = repository.save(c);
        String label;
        if (status.equals("ACCEPTED")) {
            label = "đã xác nhận lịch xem phòng";
        } else if (status.equals("RESCHEDULED")) {
            label = "đề xuất đổi lịch xem phòng";
        } else if (status.equals("CANCELLED")) {
            label = "đã hủy lịch xem phòng";
        } else if (status.equals("CONTACTED")) {
            label = "đã liên hệ với bạn";
        } else {
            label = "đã xử lý yêu cầu của bạn";
        }
        notifications.notify(c.getSender(), "CONTACT_HANDLED",
                "Yêu cầu liên hệ đã được phản hồi",
                "Chủ trọ " + label + " về phòng \""
                        + c.getRoom().getTitle() + "\".",
                "/contact-requests");
        return toItem(saved);
    }

    @Transactional
    public EngagementDtos.ContactItem rescheduleByStudent(
            Long id, EngagementDtos.ContactRescheduleRequest request, Jwt jwt) {
        User student = currentUser.requireUser(jwt);
        ContactRequest c = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu liên hệ"));
        if (!c.getSender().getId().equals(student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu này thuộc về tài khoản khác");
        }
        if (Set.of("CANCELLED", "RESOLVED").contains(c.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu xem phòng đã kết thúc");
        }
        if (request.preferredTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Vui lòng chọn thời gian xem phòng mới");
        }
        validateFutureTime(request.preferredTime());
        c.setPreferredTime(request.preferredTime());
        c.setStatus("PENDING");
        c.setHandledAt(null);
        ContactRequest saved = repository.save(c);
        notifications.notify(c.getLandlord(), "CONTACT_RESCHEDULED",
                "Người thuê đề xuất đổi lịch xem phòng",
                student.getFullName() + " đề xuất đổi lịch xem phòng tại \""
                        + c.getRoom().getTitle() + "\".",
                "/landlord/contact-requests");
        return toItem(saved);
    }

    @Transactional
    public EngagementDtos.ContactItem cancelByStudent(Long id, Jwt jwt) {
        User student = currentUser.requireUser(jwt);
        ContactRequest c = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu liên hệ"));
        if (!c.getSender().getId().equals(student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu này thuộc về tài khoản khác");
        }
        if (Set.of("CANCELLED", "RESOLVED").contains(c.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu xem phòng đã kết thúc");
        }
        c.setStatus("CANCELLED");
        c.setHandledAt(OffsetDateTime.now());
        ContactRequest saved = repository.save(c);
        notifications.notify(c.getLandlord(), "CONTACT_CANCELLED",
                "Yêu cầu xem phòng đã bị hủy",
                student.getFullName() + " đã hủy yêu cầu xem phòng tại \""
                        + c.getRoom().getTitle() + "\".",
                "/landlord/contact-requests");
        return toItem(saved);
    }

    @Transactional
    public EngagementDtos.ContactItem acceptByStudent(Long id, Jwt jwt) {
        User student = currentUser.requireUser(jwt);
        ContactRequest c = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu liên hệ"));
        if (!c.getSender().getId().equals(student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu này thuộc về tài khoản khác");
        }
        if (!c.getStatus().equals("RESCHEDULED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chỉ có thể xác nhận khi chủ trọ đã đề xuất đổi lịch");
        }
        c.setStatus("ACCEPTED");
        c.setHandledAt(OffsetDateTime.now());
        ContactRequest saved = repository.save(c);
        notifications.notify(c.getLandlord(), "CONTACT_ACCEPTED",
                "Người thuê đã xác nhận lịch xem phòng",
                student.getFullName() + " đã xác nhận lịch xem phòng tại \""
                        + c.getRoom().getTitle() + "\".",
                "/landlord/contact-requests");
        return toItem(saved);
    }

    private void validateFutureTime(OffsetDateTime preferredTime) {
        if (preferredTime.isBefore(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Thời gian xem phòng phải ở tương lai");
        }
    }
}
