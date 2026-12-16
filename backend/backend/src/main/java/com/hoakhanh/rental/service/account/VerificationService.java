package com.hoakhanh.rental.service.account;

import com.hoakhanh.rental.model.dto.account.VerificationDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.account.VerificationRequest;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.account.VerificationRequestRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class VerificationService {

    private final VerificationRequestRepository repository;
    private final RoomRepository roomRepository;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public VerificationService(
            VerificationRequestRepository repository,
            RoomRepository roomRepository,
            CurrentUserService currentUser,
            NotificationService notifications
    ) {
        this.repository = repository;
        this.roomRepository = roomRepository;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    public boolean isVerified(Long landlordId) {
        return repository.existsByLandlord_IdAndStatus(landlordId, "APPROVED");
    }

    private VerificationDtos.Item toItem(VerificationRequest r) {
        return new VerificationDtos.Item(
                r.getId(), r.getLandlord().getId(),
                r.getLandlord().getFullName(), r.getLandlord().getEmail(),
                r.getFullName(), r.getPhone(), r.getIdCardNumber(),
                r.getAddress(), r.getDocumentNote(), r.getStatus(),
                r.getReviewReason(), r.getReviewedAt(), r.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public VerificationDtos.MyStatus myStatus(Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        List<VerificationRequest> history =
                repository.findByLandlord_IdOrderByCreatedAtDesc(landlord.getId());
        String latest = history.isEmpty() ? "NONE" : history.get(0).getStatus();
        return new VerificationDtos.MyStatus(
                isVerified(landlord.getId()), latest,
                history.stream().map(this::toItem).toList());
    }

    @Transactional
    public VerificationDtos.Item submit(VerificationDtos.SubmitRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        if (isVerified(landlord.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Hồ sơ chủ trọ đã được xác minh");
        }
        boolean hasPending = repository
                .findByLandlord_IdOrderByCreatedAtDesc(landlord.getId())
                .stream().anyMatch(r -> "PENDING".equals(r.getStatus()));
        if (hasPending) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Hồ sơ đang chờ duyệt, vui lòng chờ kết quả trước khi gửi lại");
        }
        VerificationRequest r = new VerificationRequest();
        r.setLandlord(landlord);
        r.setFullName(request.fullName().trim());
        r.setPhone(request.phone().trim());
        r.setIdCardNumber(request.idCardNumber() == null ? null : request.idCardNumber().trim());
        r.setAddress(request.address().trim());
        r.setDocumentNote(request.documentNote());
        r.setStatus("PENDING");
        return toItem(repository.save(r));
    }

    @Transactional(readOnly = true)
    public List<VerificationDtos.Item> pendingForAdmin(Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        return repository.findByStatusOrderByCreatedAtAsc("PENDING")
                .stream().map(this::toItem).toList();
    }

    @Transactional
    public VerificationDtos.Item review(Long id, boolean approve,
                                         VerificationDtos.ReviewRequest request, Jwt jwt) {
        User admin = currentUser.requireRole(jwt, Role.ADMIN);
        VerificationRequest r = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ"));
        if (!"PENDING".equals(r.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Hồ sơ đã được xử lý trước đó");
        }
        String reason = request == null ? null : request.reason();
        if (!approve && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Từ chối hồ sơ phải ghi lý do");
        }
        r.setStatus(approve ? "APPROVED" : "REJECTED");
        r.setReviewReason(reason);
        r.setReviewedBy(admin);
        r.setReviewedAt(OffsetDateTime.now());
        VerificationRequest saved = repository.save(r);
        notifications.notify(saved.getLandlord(),
                approve ? "VERIFICATION_APPROVED" : "VERIFICATION_REJECTED",
                approve ? "Hồ sơ chủ trọ đã được xác minh"
                        : "Hồ sơ chủ trọ bị từ chối",
                approve ? "Bạn đã có thể đăng tin và tin sẽ được hiển thị sau khi kiểm duyệt."
                        : "Lý do: " + reason + ". Hãy bổ sung hồ sơ và gửi lại.",
                "/landlord/verification");
        if (approve) {
            // Phong nhap cua chu tro duoc chuyen sang cho duyet tin.
            for (Room room : roomRepository
                    .findByLandlord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(
                            r.getLandlord().getId())) {
                if (room.getModerationStatus() == ModerationStatus.DRAFT) {
                    room.setModerationStatus(ModerationStatus.PENDING);
                    roomRepository.save(room);
                }
            }
        }
        return toItem(saved);
    }
}
