package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.repository.billing.ContractRepository;
import com.hoakhanh.rental.model.repository.billing.DepositTransactionRepository;
import com.hoakhanh.rental.model.repository.billing.RoomReservationRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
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
public class ContractService {
    private final ContractRepository contracts;
    private final TenancyRepository tenancies;
    private final RoomReservationRepository reservations;
    private final DepositTransactionRepository depositTransactions;
    private final RoomRepository rooms;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public ContractService(ContractRepository contracts,
                           TenancyRepository tenancies,
                           RoomReservationRepository reservations,
                           DepositTransactionRepository depositTransactions,
                           RoomRepository rooms,
                           CurrentUserService currentUser,
                           NotificationService notifications) {
        this.contracts = contracts;
        this.tenancies = tenancies;
        this.reservations = reservations;
        this.depositTransactions = depositTransactions;
        this.rooms = rooms;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    @Transactional
    public ContractResponse createFromReservation(Long reservationId,
                                                   CreateContractRequest request,
                                                   Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RoomReservation reservation = reservations.findById(reservationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu giữ phòng"));
        if (!reservation.getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Yêu cầu giữ phòng thuộc về chủ trọ khác");
        }
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu giữ phòng chưa được xác nhận");
        }
        if (reservation.getDepositStatus()
                != ReservationDepositStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tiền cọc giữ phòng chưa được xác nhận");
        }
        if (reservation.getExpiresAt().isBefore(OffsetDateTime.now())) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservations.save(reservation);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yêu cầu giữ phòng đã hết hạn");
        }
        if (!request.startDate().isBefore(request.endDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày kết thúc hợp đồng phải sau ngày bắt đầu");
        }
        LocalDate moveInDate = request.moveInDate() != null
                ? request.moveInDate()
                : reservation.getPreferredMoveIn() == null
                ? request.startDate()
                : reservation.getPreferredMoveIn();
        if (moveInDate.isBefore(request.startDate())
                || moveInDate.isAfter(request.endDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày vào ở phải nằm trong thời hạn hợp đồng");
        }
        int occupantCount = request.occupantCount() == null
                ? 1 : request.occupantCount();
        if (occupantCount > reservation.getRoom().getMaxOccupants()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Số người ở vượt quá sức chứa của phòng");
        }
        if (tenancies.existsByRoom_IdAndStatus(
                reservation.getRoom().getId(), TenancyStatus.ACTIVE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Phòng đang có lượt thuê đang hoạt động");
        }

        Contract contract = new Contract();
        contract.setRoom(reservation.getRoom());
        contract.setTenant(reservation.getTenant());
        contract.setMonthlyRent(request.monthlyRent());
        contract.setDepositAmount(request.depositAmount());
        contract.setSignedDate(LocalDate.now());
        contract.setStartDate(request.startDate());
        contract.setEndDate(request.endDate());
        contract.setStatus(ContractStatus.ACTIVE);
        Contract saved = contracts.save(contract);

        Tenancy tenancy = new Tenancy();
        tenancy.setContract(saved);
        tenancy.setRoom(reservation.getRoom());
        tenancy.setTenant(reservation.getTenant());
        tenancy.setMoveInDate(moveInDate);
        tenancy.setWaterMode(request.waterMode() == null
                ? WaterMode.METERED : request.waterMode());
        tenancy.setOccupantCount(occupantCount);
        tenancy.setInitialElectricReading(
                request.initialElectricReading() == null
                        ? java.math.BigDecimal.ZERO
                        : request.initialElectricReading());
        tenancy.setInitialWaterReading(
                request.initialWaterReading() == null
                        ? java.math.BigDecimal.ZERO
                        : request.initialWaterReading());
        tenancy.setStatus(TenancyStatus.ACTIVE);
        tenancies.save(tenancy);

        if (request.depositAmount().signum() > 0) {
            DepositTransaction receipt = new DepositTransaction();
            receipt.setContract(saved);
            receipt.setTxType(DepositTxType.RECEIPT);
            receipt.setEffect(DepositEffect.CREDIT);
            receipt.setAmount(request.depositAmount());
            receipt.setReferenceNo("RES-" + reservation.getId());
            receipt.setNote("Tien coc khi ky hop dong tu yeu cau giu phong");
            receipt.setCreatedBy(landlord);
            depositTransactions.save(receipt);
        }

        reservation.setContract(saved);
        reservation.setStatus(ReservationStatus.CONVERTED);
        reservations.save(reservation);
        reservation.getRoom().setOccupancyStatus(OccupancyStatus.RENTED);
        rooms.save(reservation.getRoom());

        notifications.notify(reservation.getTenant(), "CONTRACT_CREATED",
                "Hợp đồng thuê phòng đã được lập",
                "Hợp đồng phòng \"" + reservation.getRoom().getTitle()
                        + "\" đã được lập và bắt đầu ký kết.",
                "/billing");
        return ContractResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ContractResponse> mine(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        if (user.getRole() == Role.ADMIN) {
            return contracts.findAll().stream()
                    .map(ContractResponse::from).toList();
        }
        if (user.getRole() == Role.LANDLORD) {
            return contracts.findByRoom_Landlord_IdOrderByCreatedAtDesc(user.getId())
                    .stream().map(ContractResponse::from).toList();
        }
        return contracts.findByTenant_IdOrderByCreatedAtDesc(user.getId())
                .stream().map(ContractResponse::from).toList();
    }

    @Transactional
    public ContractResponse extend(Long contractId,
                                   ExtendContractRequest request,
                                   Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        Contract contract = contracts.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy hợp đồng"));
        if (!contract.getRoom().getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Hợp đồng thuộc về chủ trọ khác");
        }
        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chỉ có thể gia hạn hợp đồng đang hoạt động");
        }
        if (contract.getEndDate() != null
                && !request.endDate().isAfter(contract.getEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày gia hạn phải sau ngày kết thúc hiện tại");
        }
        contract.setEndDate(request.endDate());
        Contract saved = contracts.save(contract);
        notifications.notify(contract.getTenant(), "CONTRACT_EXTENDED",
                "Hợp đồng thuê phòng đã được gia hạn",
                "Hợp đồng phòng \"" + contract.getRoom().getTitle()
                        + "\" đã được gia hạn đến " + request.endDate() + ".",
                "/billing");
        return ContractResponse.from(saved);
    }
}
