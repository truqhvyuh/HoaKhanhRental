package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.TenancyOperationsDtos.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.repository.billing.TenancyResidentRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyVehicleRepository;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class TenancyRosterService {
    private final BillingAccess access;
    private final TenancyRepository tenancies;
    private final TenancyResidentRepository residents;
    private final TenancyVehicleRepository vehicles;
    private final NotificationService notifications;

    public TenancyRosterService(BillingAccess access, TenancyRepository tenancies,
                                TenancyResidentRepository residents,
                                TenancyVehicleRepository vehicles,
                                NotificationService notifications) {
        this.access = access;
        this.tenancies = tenancies;
        this.residents = residents;
        this.vehicles = vehicles;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<ResidentItem> residents(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return residents.findByTenancy_IdOrderById(tenancyId).stream()
                .map(ResidentItem::from).toList();
    }

    @Transactional
    public ResidentItem addResident(Long tenancyId, ResidentRequest body, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = lockReadable(tenancyId, user);
        requireActive(tenancy);
        if (tenancy.getOccupantCount() >= tenancy.getRoom().getMaxOccupants()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Số người đã đạt sức chứa tối đa của phòng");
        }
        TenancyResident resident = new TenancyResident();
        resident.setTenancy(tenancy);
        resident.setFullName(body.fullName().trim());
        resident.setPhone(clean(body.phone()));
        resident.setEmail(clean(body.email()));
        resident.setNote(clean(body.note()));
        resident.setCreatedBy(user);
        TenancyResident saved = residents.save(resident);
        tenancy.setOccupantCount(tenancy.getOccupantCount() + 1);
        tenancies.save(tenancy);
        return ResidentItem.from(saved);
    }

    @Transactional
    public void removeResident(Long residentId, Jwt jwt) {
        User user = access.currentUser(jwt);
        TenancyResident resident = residents.findById(residentId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = lockReadable(resident.getTenancy().getId(), user);
        requireActive(tenancy);
        if (!resident.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Thành viên này đã được gỡ khỏi lượt thuê");
        }
        resident.setActive(false);
        residents.save(resident);
        tenancy.setOccupantCount(Math.max(1, tenancy.getOccupantCount() - 1));
        tenancies.save(tenancy);
    }

    @Transactional(readOnly = true)
    public List<VehicleItem> vehicles(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return vehicles.findByTenancy_IdOrderByCreatedAtDesc(tenancyId).stream()
                .map(VehicleItem::from).toList();
    }

    @Transactional
    public VehicleItem registerVehicle(Long tenancyId,
                                       VehicleCreateRequest body, Jwt jwt) {
        User tenant = access.currentUser(jwt);
        Tenancy tenancy = access.lockForTenant(tenancyId, tenant);
        requireActive(tenancy);
        String plate = body.licensePlate().trim().toUpperCase();
        if (vehicles.existsByTenancy_IdAndLicensePlateIgnoreCaseAndStatusNot(
                tenancyId, plate, VehicleStatus.REMOVED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Biển số này đã được đăng ký cho lượt thuê");
        }
        TenancyVehicle vehicle = new TenancyVehicle();
        vehicle.setTenancy(tenancy);
        vehicle.setRegisteredBy(tenant);
        vehicle.setLicensePlate(plate);
        vehicle.setVehicleType(body.vehicleType().trim());
        vehicle.setDescription(clean(body.description()));
        vehicle.setMonthlyParkingFee(BigDecimal.ZERO);
        TenancyVehicle saved = vehicles.save(vehicle);
        notifications.notify(tenancy.getRoom().getLandlord(), "VEHICLE_REGISTRATION",
                "Có đăng ký phương tiện mới",
                tenant.getFullName() + " đăng ký phương tiện "
                        + plate + " cho phòng " + tenancy.getRoom().getTitle() + ".",
                "/rental-operations");
        return VehicleItem.from(saved);
    }

    @Transactional
    public VehicleItem decideVehicle(Long vehicleId,
                                     VehicleDecisionRequest body, Jwt jwt) {
        User manager = access.currentUser(jwt);
        access.requireManagerRole(manager);
        TenancyVehicle vehicle = vehicles.findById(vehicleId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = access.lockForManager(vehicle.getTenancy().getId(), manager);
        if (vehicle.getStatus() != VehicleStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Đăng ký phương tiện đã được xử lý");
        }
        vehicle.setStatus(Boolean.TRUE.equals(body.approve())
                ? VehicleStatus.APPROVED : VehicleStatus.REJECTED);
        vehicle.setMonthlyParkingFee(Boolean.TRUE.equals(body.approve())
                ? body.monthlyParkingFee() : BigDecimal.ZERO);
        vehicle.setDecisionNote(clean(body.note()));
        vehicle.setDecidedBy(manager);
        vehicle.setDecidedAt(OffsetDateTime.now());
        vehicle.setApprovedAt(Boolean.TRUE.equals(body.approve())
                ? OffsetDateTime.now() : null);
        TenancyVehicle saved = vehicles.save(vehicle);
        notifications.notify(tenancy.getTenant(), "VEHICLE_REGISTRATION",
                Boolean.TRUE.equals(body.approve())
                        ? "Phương tiện đã được duyệt"
                        : "Đăng ký phương tiện bị từ chối",
                "Phương tiện " + vehicle.getLicensePlate()
                        + (Boolean.TRUE.equals(body.approve())
                        ? " được duyệt. Phí gửi xe: "
                                + body.monthlyParkingFee().toPlainString() + " đ/tháng."
                        : " chưa được duyệt.")
                        + noteSuffix(body.note()),
                "/rental-operations");
        return VehicleItem.from(saved);
    }

    @Transactional
    public VehicleItem removeVehicle(Long vehicleId, Jwt jwt) {
        User user = access.currentUser(jwt);
        TenancyVehicle vehicle = vehicles.findById(vehicleId)
                .orElseThrow(access::notFound);
        Tenancy tenancy = lockReadable(vehicle.getTenancy().getId(), user);
        requireActive(tenancy);
        if (vehicle.getStatus() == VehicleStatus.REMOVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Phương tiện đã được gỡ");
        }
        vehicle.setStatus(VehicleStatus.REMOVED);
        vehicle.setRemovedAt(OffsetDateTime.now());
        vehicle.setDecidedBy(user);
        vehicle.setDecidedAt(OffsetDateTime.now());
        return VehicleItem.from(vehicles.save(vehicle));
    }

    private Tenancy lockReadable(Long tenancyId, User user) {
        return user.getRole() == Role.LANDLORD || user.getRole() == Role.ADMIN
                ? access.lockForManager(tenancyId, user)
                : access.lockForTenant(tenancyId, user);
    }

    private void requireActive(Tenancy tenancy) {
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Lượt thuê đã kết thúc");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String noteSuffix(String note) {
        return note == null || note.isBlank() ? "" : " Ghi chú: " + note.trim();
    }
}
