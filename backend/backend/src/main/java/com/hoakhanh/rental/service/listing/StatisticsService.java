package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.StatisticsDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.account.VerificationRequestRepository;
import com.hoakhanh.rental.model.repository.listing.ListingReportRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.model.entity.billing.ContractStatus;
import com.hoakhanh.rental.model.entity.billing.Invoice;
import com.hoakhanh.rental.model.repository.billing.ContractRepository;
import com.hoakhanh.rental.model.repository.billing.InvoiceRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Set;
import java.util.stream.Collectors;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.List;

@Service
public class StatisticsService {

    private final RoomRepository roomRepository;
    private final ListingReportRepository reportRepository;
    private final VerificationRequestRepository verificationRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUser;
    private final ContractRepository contractRepository;
    private final InvoiceRepository invoiceRepository;
    private final JdbcTemplate jdbc;

    public StatisticsService(RoomRepository roomRepository,
                             ListingReportRepository reportRepository,
                             VerificationRequestRepository verificationRepository,
                             UserRepository userRepository,
                             CurrentUserService currentUser,
                             ContractRepository contractRepository,
                             InvoiceRepository invoiceRepository,
                             JdbcTemplate jdbc) {
        this.roomRepository = roomRepository;
        this.reportRepository = reportRepository;
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
        this.contractRepository = contractRepository;
        this.invoiceRepository = invoiceRepository;
        this.jdbc = jdbc;
    }

    private Set<Long> managerAreaIds(User user) {
        return jdbc.queryForList("SELECT area_id FROM area_managers WHERE manager_id=? AND active=TRUE", Long.class, user.getId())
                .stream().collect(Collectors.toSet());
    }
    private boolean inScope(User user, Long landlordId) {
        return user.getRole() == Role.ADMIN || landlordId.equals(user.getId());
    }
    private boolean roomInScope(User user, Room room) {
        if (user.getRole() == Role.ADMIN) return true;
        if (user.getRole() == Role.LANDLORD) return room.getLandlord().getId().equals(user.getId());
        if (user.getRole() == Role.MANAGER) return room.getRentalAreaId() != null && managerAreaIds(user).contains(room.getRentalAreaId());
        return false;
    }

    private List<Room> scopedRooms(User user) {
        if (user.getRole() == Role.ADMIN) {
            return roomRepository.findByDeletedAtIsNullOrderByCreatedAtDesc();
        }
        if (user.getRole() == Role.LANDLORD) {
            return roomRepository
                    .findByLandlord_IdAndDeletedAtIsNullOrderByCreatedAtDesc(user.getId());
        }
        if (user.getRole() == Role.MANAGER) {
            return roomRepository.findByDeletedAtIsNullOrderByCreatedAtDesc().stream()
                    .filter(r -> roomInScope(user, r)).toList();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Tài khoản không có quyền xem thống kê");
    }

    private String scope(User user) {
        return user.getRole() == Role.ADMIN ? "ALL" : "OWN";
    }

    @Transactional(readOnly = true)
    public StatisticsDtos.Statistics statistics(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        List<Room> rooms = scopedRooms(user);
        long rented = rooms.stream()
                .filter(r -> r.getOccupancyStatus() == OccupancyStatus.RENTED).count();
        long available = rooms.stream()
                .filter(r -> r.getOccupancyStatus() == OccupancyStatus.AVAILABLE
                        && r.getModerationStatus() == ModerationStatus.APPROVED).count();
        long pending = rooms.stream()
                .filter(r -> r.getModerationStatus() == ModerationStatus.PENDING).count();
        long draft = rooms.stream()
                .filter(r -> r.getModerationStatus() == ModerationStatus.DRAFT).count();
        long hidden = rooms.stream()
                .filter(r -> r.getVisibilityStatus() == VisibilityStatus.HIDDEN).count();
        double occupancy = rooms.isEmpty() ? 0
                : BigDecimal.valueOf(rented * 100.0 / rooms.size())
                    .setScale(1, RoundingMode.HALF_UP).doubleValue();
        BigDecimal contractRent = contractRepository.findAll().stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .filter(c -> roomInScope(user, c.getRoom()))
                .map(c -> c.getMonthlyRent())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expectedRent = contractRent.signum() > 0 ? contractRent
                : rooms.stream()
                    .filter(r -> r.getOccupancyStatus() == OccupancyStatus.RENTED)
                    .map(Room::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal availableRent = rooms.stream()
                .filter(r -> r.getOccupancyStatus() == OccupancyStatus.AVAILABLE
                        && r.getModerationStatus() == ModerationStatus.APPROVED)
                .map(Room::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenses = jdbc.queryForObject(
            "SELECT COALESCE(SUM(amount),0) FROM operating_expenses e WHERE date_trunc('month', expense_month)=date_trunc('month', CURRENT_DATE) AND (" +
            (user.getRole() == Role.ADMIN ? "TRUE" : user.getRole() == Role.LANDLORD
                ? "EXISTS (SELECT 1 FROM rental_areas a WHERE a.id=e.area_id AND a.landlord_id=" + user.getId() + ")"
                : "EXISTS (SELECT 1 FROM area_managers am WHERE am.area_id=e.area_id AND am.manager_id=" + user.getId() + " AND am.active=TRUE)") + ")",
            BigDecimal.class);
        if (expenses == null) expenses = BigDecimal.ZERO;
        return new StatisticsDtos.Statistics(scope(user), rooms.size(),
                available, rented, pending, draft, hidden, occupancy,
                expectedRent, availableRent,
                "Khoản thu dự kiến tính theo tiền thuê tháng trong hợp đồng đang "
                        + "hoạt động; nếu chưa có hợp đồng thì tính theo giá phòng đang "
                        + "có người thuê. Đây là khoản dự kiến mỗi tháng, không phải số "
                        + "tiền đã thu thực tế. Lợi nhuận ước tính bằng khoản thu dự kiến trừ chi phí vận hành tháng này.",
                expenses, expectedRent.subtract(expenses));
    }

    @Transactional(readOnly = true)
    public StatisticsDtos.Operations operations(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        List<Room> rooms = scopedRooms(user);
        boolean admin = user.getRole() == Role.ADMIN;
        long pendingListings = rooms.stream()
                .filter(r -> r.getModerationStatus() == ModerationStatus.PENDING).count();
        long hidden = rooms.stream()
                .filter(r -> r.getVisibilityStatus() == VisibilityStatus.HIDDEN).count();
        long rented = rooms.stream()
                .filter(r -> r.getOccupancyStatus() == OccupancyStatus.RENTED).count();
        long pendingReports = admin
                ? reportRepository.findByStatusOrderByCreatedAtAsc("PENDING").size()
                : reportRepository.findByStatusOrderByCreatedAtAsc("PENDING").stream()
                    .filter(r -> r.getRoom().getLandlord().getId().equals(user.getId()))
                    .count();
        long unverified = 0;
        if (admin) {
            unverified = userRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(u -> u.getRole() == Role.LANDLORD && u.isActive())
                    .filter(u -> !verificationRepository
                            .existsByLandlord_IdAndStatus(u.getId(), "APPROVED"))
                    .count();
        } else if (user.getRole() == Role.LANDLORD && !verificationRepository
                .existsByLandlord_IdAndStatus(user.getId(), "APPROVED")) {
            unverified = 1;
        }
        List<StatisticsDtos.ReminderItem> reminders = new ArrayList<>();
        for (Room room : rooms) {
            if (room.getModerationStatus() == ModerationStatus.PENDING) {
                reminders.add(new StatisticsDtos.ReminderItem("PENDING_LISTING",
                        "Tin chờ duyệt: " + room.getTitle(),
                        "Tin đang chờ quản trị viên kiểm duyệt", room.getId()));
            }
            if (room.getModerationStatus() == ModerationStatus.DRAFT) {
                reminders.add(new StatisticsDtos.ReminderItem("DRAFT_LISTING",
                        "Tin nháp: " + room.getTitle(),
                        "Chủ trọ chưa xác minh hồ sơ nên tin đang ở dạng nháp", room.getId()));
            }
            if (room.getVisibilityStatus() == VisibilityStatus.HIDDEN
                    && room.getModerationStatus() == ModerationStatus.APPROVED) {
                reminders.add(new StatisticsDtos.ReminderItem("HIDDEN_LISTING",
                        "Tin đang ẩn: " + room.getTitle(),
                        "Kiểm tra lý do ẩn tin và xử lý báo cáo nếu có", room.getId()));
            }
        }
        if (pendingReports > 0) {
            reminders.add(new StatisticsDtos.ReminderItem("PENDING_REPORTS",
                    "Có " + pendingReports + " báo cáo tin chưa xử lý",
                    admin ? "Vào mục Báo cáo tin để xử lý"
                          : "Tin của bạn đang có báo cáo chờ quản trị viên xử lý",
                    null));
        }
        if (unverified > 0) {
            reminders.add(new StatisticsDtos.ReminderItem("UNVERIFIED_LANDLORD",
                    admin ? "Có " + unverified + " chủ trọ chưa xác minh hồ sơ"
                          : "Hồ sơ chủ trọ của bạn chưa được xác minh",
                    "Xác minh hồ sơ để được đăng tin công khai", null));
        }
        List<Invoice> openInvoices = invoiceRepository.findAll().stream()
                .filter(Invoice::isOpen)
                .filter(i -> inScope(user,
                        i.getTenancy().getRoom().getLandlord().getId()))
                .toList();
        BigDecimal debt = openInvoices.stream().map(Invoice::outstanding)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long overdue = openInvoices.stream()
                .filter(i -> i.getDueDate() != null
                        && i.getDueDate().isBefore(LocalDate.now()))
                .count();
        if (!openInvoices.isEmpty()) {
            reminders.add(0, new StatisticsDtos.ReminderItem("OPEN_INVOICES",
                    "Có " + openInvoices.size() + " hóa đơn chưa thanh toán đủ",
                    "Tổng công nợ " + debt.toPlainString() + " đồng"
                            + (overdue > 0 ? ", trong đó " + overdue + " hóa đơn đã quá hạn" : "")
                            + ". Vào mục Hóa đơn và thanh toán để xử lý.",
                    null));
        }
        return new StatisticsDtos.Operations(scope(user), pendingListings,
                pendingReports, unverified, hidden, rented,
                debt,
                "Công nợ tính từ các hóa đơn đã chốt chưa thanh toán đủ trong "
                        + "phạm vi quyền của tài khoản. Hóa đơn nháp và hóa đơn đã hủy "
                        + "không tính vào công nợ.",
                reminders);
    }
}
