package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.billing.IncidentUpdateRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyIncidentRepository;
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
public class IncidentService {
    private static final Set<String> PRIORITIES =
            Set.of("LOW", "NORMAL", "HIGH", "URGENT");
    private final BillingAccess access;
    private final TenancyIncidentRepository incidents;
    private final IncidentUpdateRepository updates;
    private final UserRepository users;
    private final NotificationService notifications;

    public IncidentService(BillingAccess access, TenancyIncidentRepository incidents,
                           IncidentUpdateRepository updates,
                           UserRepository users,
                           NotificationService notifications) {
        this.access = access;
        this.incidents = incidents;
        this.updates = updates;
        this.users = users;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<IncidentItem> list(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return incidents.findByTenancy_IdOrderByCreatedAtDesc(tenancyId).stream()
                .map(this::toItem).toList();
    }

    @Transactional
    public IncidentItem create(Long tenancyId, IncidentCreateRequest body, Jwt jwt) {
        User reporter = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, reporter);
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Lượt thuê đã kết thúc");
        }
        String priority = body.priority() == null || body.priority().isBlank()
                ? "NORMAL" : body.priority().trim().toUpperCase();
        if (!PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mức độ sự cố không hợp lệ");
        }
        TenancyIncident incident = new TenancyIncident();
        incident.setTenancy(tenancy);
        incident.setReporter(reporter);
        incident.setTitle(body.title().trim());
        incident.setDescription(body.description().trim());
        incident.setPriority(priority);
        TenancyIncident saved = incidents.save(incident);
        addUpdate(saved, reporter, null, IncidentStatus.OPEN,
                "Đã tiếp nhận báo cáo sự cố.");
        notifications.notify(tenancy.getRoom().getLandlord(), "TENANCY_INCIDENT",
                "Có báo cáo sự cố mới",
                reporter.getFullName() + " báo sự cố tại phòng "
                        + tenancy.getRoom().getTitle() + ": " + body.title().trim(),
                "/rental-operations");
        return toItem(saved);
    }

    @Transactional
    public IncidentItem assign(Long incidentId, IncidentAssignRequest body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        TenancyIncident incident = incidents.findById(incidentId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(
                incident.getTenancy().getId(), manager);
        if (incident.getStatus() == IncidentStatus.RESOLVED
                || incident.getStatus() == IncidentStatus.REJECTED) {
            throw conflict("Sự cố đã được đóng");
        }
        User assignee = users.findById(body.assigneeId())
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Không tìm thấy người được giao"));
        boolean eligible = assignee.getRole() == Role.ADMIN
                || assignee.getId().equals(tenancy.getRoom().getLandlord().getId());
        if (!eligible) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Chỉ có thể giao sự cố cho chủ trọ phụ trách hoặc quản trị viên");
        }
        IncidentStatus previous = incident.getStatus();
        incident.setAssignee(assignee);
        incident.setStatus(IncidentStatus.ASSIGNED);
        TenancyIncident saved = incidents.save(incident);
        addUpdate(saved, manager, previous, IncidentStatus.ASSIGNED,
                body.message().trim());
        notifications.notify(assignee, "TENANCY_INCIDENT_ASSIGNED",
                "Bạn được giao xử lý sự cố",
                "Sự cố \"" + incident.getTitle() + "\" tại phòng "
                        + tenancy.getRoom().getTitle() + " đã được giao cho bạn.",
                "/rental-operations");
        notifications.notify(tenancy.getTenant(), "TENANCY_INCIDENT_UPDATE",
                "Sự cố đã được giao xử lý",
                "Sự cố \"" + incident.getTitle() + "\" đã được giao cho "
                        + assignee.getFullName() + ".",
                "/rental-operations");
        return toItem(saved);
    }

    @Transactional
    public IncidentItem progress(Long incidentId,
                                 IncidentProgressRequest body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        TenancyIncident incident = incidents.findById(incidentId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(
                incident.getTenancy().getId(), manager);
        if (manager.getRole() != Role.ADMIN
                && (incident.getAssignee() == null
                || !incident.getAssignee().getId().equals(manager.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Chỉ người được phân công hoặc quản trị viên mới được cập nhật tiến độ");
        }
        if (incident.getAssignee() == null
                || incident.getStatus() == IncidentStatus.OPEN
                || incident.getStatus() == IncidentStatus.RESOLVED
                || incident.getStatus() == IncidentStatus.REJECTED) {
            throw conflict("Cần giao sự cố trước khi cập nhật tiến độ");
        }
        IncidentStatus next = body.status();
        if (next != IncidentStatus.IN_PROGRESS
                && next != IncidentStatus.RESOLVED
                && next != IncidentStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Trạng thái tiến độ không hợp lệ");
        }
        IncidentStatus previous = incident.getStatus();
        incident.setStatus(next);
        TenancyIncident saved = incidents.save(incident);
        addUpdate(saved, manager, previous, next, body.message().trim());
        notifications.notify(tenancy.getTenant(), "TENANCY_INCIDENT_UPDATE",
                "Cập nhật sự cố: " + incident.getTitle(),
                body.message().trim(),
                "/rental-operations");
        return toItem(saved);
    }

    private IncidentItem toItem(TenancyIncident incident) {
        return new IncidentItem(incident.getId(), incident.getTenancy().getId(),
                incident.getTenancy().getRoom().getTitle(),
                incident.getReporter().getFullName(), incident.getTitle(),
                incident.getDescription(), incident.getPriority(),
                incident.getStatus().name(),
                incident.getAssignee() == null ? null : incident.getAssignee().getId(),
                incident.getAssignee() == null ? null : incident.getAssignee().getFullName(),
                incident.getCreatedAt(),
                updates.findByIncident_IdOrderByCreatedAtAsc(incident.getId())
                        .stream().map(IncidentUpdateItem::from).toList());
    }

    private void addUpdate(TenancyIncident incident, User actor,
                          IncidentStatus previous, IncidentStatus status,
                          String message) {
        IncidentUpdate update = new IncidentUpdate();
        update.setIncident(incident);
        update.setActor(actor);
        update.setPreviousStatus(previous == null ? null : previous.name());
        update.setStatus(status.name());
        update.setMessage(message);
        update.setCreatedAt(OffsetDateTime.now());
        updates.save(update);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
