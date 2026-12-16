package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.ReportDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.listing.ListingReport;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.listing.ListingReportRepository;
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

@Service
public class ListingReportService {

    public static final int AUTO_HIDE_THRESHOLD = 3;

    private final ListingReportRepository reportRepository;
    private final RoomRepository roomRepository;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public ListingReportService(ListingReportRepository reportRepository,
                                RoomRepository roomRepository,
                                CurrentUserService currentUser,
                                NotificationService notifications) {
        this.reportRepository = reportRepository;
        this.roomRepository = roomRepository;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    private ReportDtos.Item toItem(ListingReport r) {
        return new ReportDtos.Item(r.getId(), r.getRoom().getId(),
                r.getRoom().getTitle(), r.getReporter().getId(),
                r.getReporter().getFullName(), r.getReason(), r.getDetail(),
                r.getStatus(), r.getResolutionNote(), r.getResolvedAt(),
                r.getCreatedAt(),
                reportRepository.countByRoom_IdAndStatus(r.getRoom().getId(), "PENDING"));
    }

    @Transactional
    public ReportDtos.Item report(Long roomId, ReportDtos.CreateRequest request, Jwt jwt) {
        User reporter = currentUser.requireUser(jwt);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tin đăng"));
        if (room.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy tin đăng");
        }
        if (room.getLandlord().getId().equals(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không thể báo cáo tin đăng của chính mình");
        }
        if (reportRepository.existsByRoom_IdAndReporter_Id(roomId, reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bạn đã báo cáo tin này rồi, mỗi tài khoản chỉ báo một lần");
        }
        ListingReport report = new ListingReport();
        report.setRoom(room);
        report.setReporter(reporter);
        report.setReason(request.reason().trim());
        report.setDetail(request.detail());
        report.setStatus("PENDING");
        ListingReport saved = reportRepository.save(report);
        notifications.notifyAdmins("LISTING_REPORT",
                "Có báo cáo tin mới",
                "Tin \"" + room.getTitle() + "\" bị báo cáo: "
                        + saved.getReason() + ".",
                "/admin/reports");
        long pending = reportRepository.countByRoom_IdAndStatus(roomId, "PENDING");
        if (pending >= AUTO_HIDE_THRESHOLD
                && room.getVisibilityStatus() == VisibilityStatus.VISIBLE) {
            room.setVisibilityStatus(VisibilityStatus.HIDDEN);
            roomRepository.save(room);
        }
        return toItem(saved);
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.Item> pendingForAdmin(Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        return reportRepository.findByStatusOrderByCreatedAtAsc("PENDING")
                .stream().map(this::toItem).toList();
    }

    @Transactional
    public ReportDtos.Item resolve(Long reportId,
                                   ReportDtos.ResolveRequest request, Jwt jwt) {
        User admin = currentUser.requireRole(jwt, Role.ADMIN);
        ListingReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo"));
        if (!"PENDING".equals(report.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Báo cáo đã được xử lý trước đó");
        }
        String action = request.action() == null ? "" : request.action().trim().toUpperCase();
        Room room = report.getRoom();
        switch (action) {
            case "HIDE_LISTING" -> {
                room.setVisibilityStatus(VisibilityStatus.HIDDEN);
                roomRepository.save(room);
                report.setStatus("RESOLVED");
            }
            case "RESTORE_LISTING" -> {
                room.setVisibilityStatus(VisibilityStatus.VISIBLE);
                roomRepository.save(room);
                report.setStatus("RESOLVED");
            }
            case "DISMISS" -> report.setStatus("DISMISSED");
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Hành động xử lý không hợp lệ");
        }
        report.setResolutionNote(request.resolutionNote());
        report.setResolvedBy(admin);
        report.setResolvedAt(OffsetDateTime.now());
        return toItem(reportRepository.save(report));
    }
}
