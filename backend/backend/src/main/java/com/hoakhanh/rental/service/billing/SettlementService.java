package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.*;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * FR-37: quyet toan khi tra phong va hoan coc.
 * Quy trinh: create (lap quyet toan, doi tru) -> refund (neu con coc)
 * hoac thu them qua FR-34 -> complete (thanh ly).
 */
@Service
public class SettlementService {

    private final SettlementRepository settlements;
    private final InvoiceRepository invoices;
    private final InvoiceDisputeRepository disputes;
    private final MeterReadingRepository readings;
    private final RoomRepository rooms;
    private final TenancyRepository tenancies;
    private final MoveOutRequestRepository moveOutRequests;
    private final ParkingChargeCalculator parkingCharges;
    private final InvoiceCalculator calculator;
    private final MeterReadingService meterReadingService;
    private final PaymentService paymentService;
    private final DepositService depositService;
    private final BillingAccess access;
    private final AuditService audit;

    public SettlementService(SettlementRepository settlements,
                             InvoiceRepository invoices,
                             InvoiceDisputeRepository disputes,
                             MeterReadingRepository readings,
                             RoomRepository rooms,
                             TenancyRepository tenancies,
                             MoveOutRequestRepository moveOutRequests,
                             ParkingChargeCalculator parkingCharges,
                             InvoiceCalculator calculator,
                             MeterReadingService meterReadingService,
                             PaymentService paymentService,
                             DepositService depositService,
                             BillingAccess access, AuditService audit) {
        this.settlements = settlements;
        this.invoices = invoices;
        this.disputes = disputes;
        this.readings = readings;
        this.rooms = rooms;
        this.tenancies = tenancies;
        this.moveOutRequests = moveOutRequests;
        this.parkingCharges = parkingCharges;
        this.calculator = calculator;
        this.meterReadingService = meterReadingService;
        this.paymentService = paymentService;
        this.depositService = depositService;
        this.access = access;
        this.audit = audit;
    }

    @Transactional
    public SettlementResponse create(Long tenancyId,
                                     CreateSettlementRequest req, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, user);
        Contract contract = tenancy.getContract();

        if (tenancy.getStatus() != TenancyStatus.ACTIVE
                || contract.getStatus() != ContractStatus.ACTIVE) {
            throw conflict("Tenancy or contract is not active");
        }
        if (moveOutRequests.existsByTenancy_IdAndStatusIn(tenancyId,
                List.of(MoveOutStatus.REQUESTED, MoveOutStatus.SCHEDULED))) {
            throw conflict("Complete or cancel the room-return inspection before settlement");
        }
        if (settlements.findByTenancy_Id(tenancyId).isPresent()) {
            throw conflict("A settlement already exists for this tenancy");
        }
        LocalDate today = BillingTime.today();
        LocalDate moveOut = req.moveOutDate();
        if (moveOut.isBefore(tenancy.getMoveInDate()) || moveOut.isAfter(today)) {
            throw bad("Move-out date must be between the move-in date and today");
        }
        if (invoices.existsByTenancy_IdAndStatus(tenancyId, InvoiceStatus.DRAFT)) {
            throw conflict("Issue or cancel draft invoices before settlement");
        }
        if (disputes.existsByInvoice_Tenancy_IdAndStatus(tenancyId,
                DisputeStatus.OPEN)) {
            throw conflict("Resolve open invoice disputes before settlement");
        }
        if (readings.existsByTenancy_IdAndStatus(tenancyId,
                ReadingStatus.DISPUTED)) {
            throw conflict("Resolve disputed meter readings before settlement");
        }

        YearMonth finalPeriod = YearMonth.from(moveOut);
        LocalDate periodStart = finalPeriod.atDay(1);
        boolean finalMonthBilled = invoices
                .findFirstByTenancy_IdAndInvoiceTypeAndPeriodMonthAndStatusNot(
                        tenancyId, InvoiceType.MONTHLY, periodStart,
                        InvoiceStatus.CANCELLED).isPresent();

        Invoice invoice = new Invoice();
        invoice.setTenancy(tenancy);
        invoice.setInvoiceType(InvoiceType.SETTLEMENT);
        invoice.setPeriodMonth(periodStart);
        invoice.setCreatedBy(user);
        invoice.setNote("Settlement on move-out " + moveOut);

        List<InvoiceCalculator.Charge> charges = new ArrayList<>();
        for (MoveOutRequest inspection : moveOutRequests
                .findByTenancy_IdAndStatusOrderByCreatedAtDesc(
                        tenancyId, MoveOutStatus.INSPECTED)) {
            for (MoveOutAsset asset : inspection.getAssets()) {
                if (asset.getEstimatedCharge().signum() > 0) {
                    charges.add(new InvoiceCalculator.Charge(
                            "Khấu trừ tài sản: " + asset.getAssetName(),
                            BigDecimal.ONE, asset.getEstimatedCharge(),
                            asset.getEstimatedCharge(), null));
                }
            }
        }
        MeterReading finalReading = null;
        if (!finalMonthBilled) {
            if (req.electricEnd() == null) {
                throw bad("Final electric reading is required");
            }
            finalReading = meterReadingService.saveReading(tenancy, finalPeriod,
                    req.electricEnd(), req.waterEnd(), req.electricPhotoUrl(),
                    req.waterPhotoUrl(), user, true);
            invoice.setMeterReading(finalReading);
            charges.addAll(calculator.charges(tenancy, finalReading,
                    periodStart, moveOut));
            charges.addAll(parkingCharges.charges(tenancyId, finalPeriod, moveOut));
        }
        if (req.deductions() != null) {
            for (DeductionLine d : req.deductions()) {
                charges.add(new InvoiceCalculator.Charge(
                        "Khấu trừ: " + d.description().trim(), BigDecimal.ONE,
                        d.amount(), d.amount(), null));
            }
        }
        InvoiceService.addCharges(invoice, charges);
        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssuedAt(OffsetDateTime.now());
        invoice.setDueDate(today);
        invoice.refreshPaymentStatus();
        Invoice settlementInvoice = invoices.save(invoice);
        if (finalReading != null) {
            meterReadingService.lock(finalReading, settlementInvoice.getId());
        }

        // Cac khoan con phai thu (ke ca hoa don quyet toan vua lap)
        List<Invoice> open = openInvoices(tenancyId);
        BigDecimal totalDue = sumOutstanding(open);
        BigDecimal depositBefore = depositService.balance(contract.getId());

        // 1) Dung so du nop thua truoc
        BigDecimal credit = paymentService.creditBalance(tenancyId);
        for (Invoice inv : open) {
            BigDecimal x = credit.min(inv.outstanding());
            if (x.signum() > 0) {
                paymentService.recordApplication(inv,
                        PaymentType.CREDIT_ALLOCATION, x, x, BigDecimal.ZERO,
                        OffsetDateTime.now(), null,
                        "Credit applied at settlement", user);
                credit = credit.subtract(x);
            }
        }
        // 2) Doi tru tien coc, tung hoa don theo thu tu cu -> moi
        BigDecimal deposit = depositBefore;
        BigDecimal offsetTotal = BigDecimal.ZERO;
        for (Invoice inv : open) {
            BigDecimal x = deposit.min(inv.outstanding());
            if (x.signum() > 0) {
                depositService.applyOffset(tenancy, inv, x, user,
                        "Offset at settlement");
                deposit = deposit.subtract(x);
                offsetTotal = offsetTotal.add(x);
            }
        }
        BigDecimal remainingDue = sumOutstanding(open);

        Settlement s = new Settlement();
        s.setTenancy(tenancy);
        s.setSettlementInvoice(settlementInvoice);
        s.setMoveOutDate(moveOut);
        s.setTotalDue(totalDue);
        s.setDepositBalanceBefore(depositBefore);
        s.setOffsetAmount(offsetTotal);
        s.setCreatedBy(user);
        if (remainingDue.signum() > 0) {
            s.setResult(SettlementResult.COLLECT_MORE);
            s.setCollectAmount(remainingDue);
        } else if (deposit.signum() > 0) {
            s.setResult(SettlementResult.REFUND);
            s.setRefundAmount(deposit);
        } else {
            s.setResult(SettlementResult.EXACT);
        }
        Settlement saved = settlements.save(s);
        audit.log(user, "SETTLEMENT_CREATE", "Settlement", saved.getId(),
                "tenancy=" + tenancyId + ", result=" + saved.getResult()
                        + ", totalDue=" + totalDue + ", offset=" + offsetTotal
                        + ", refund=" + saved.getRefundAmount()
                        + ", collect=" + saved.getCollectAmount());
        return toResponse(saved);
    }

    /** Ghi hoan coc phan con lai (chi mot lan). */
    @Transactional
    public SettlementResponse refund(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, user);
        Settlement s = pending(tenancyId);
        if (s.getResult() != SettlementResult.REFUND) {
            throw conflict("This settlement has no deposit to refund");
        }
        if (s.isRefundRecorded()) {
            throw conflict("The deposit refund has already been recorded");
        }
        depositService.recordRefund(tenancy, s.getRefundAmount(), user);
        s.setRefundRecorded(true);
        audit.log(user, "SETTLEMENT_REFUND", "Settlement", s.getId(),
                "amount=" + s.getRefundAmount());
        return toResponse(settlements.save(s));
    }

    /** Thanh ly: chi khi het nghia vu va da xu ly xong tien coc. */
    @Transactional
    public SettlementResponse complete(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, user);
        Settlement s = pending(tenancyId);
        Contract contract = tenancy.getContract();

        if (s.getResult() == SettlementResult.REFUND && !s.isRefundRecorded()) {
            throw conflict("Record the deposit refund before completing");
        }
        if (!openInvoices(tenancyId).isEmpty()) {
            throw conflict("There are still unpaid invoices");
        }
        if (depositService.balance(contract.getId()).signum() != 0) {
            throw conflict("The deposit has not been fully processed");
        }
        s.setStatus(SettlementStatus.COMPLETED);
        s.setCompletedAt(OffsetDateTime.now());
        tenancy.setStatus(TenancyStatus.ENDED);
        tenancy.setMoveOutDate(s.getMoveOutDate());
        contract.setStatus(ContractStatus.LIQUIDATED);
        tenancies.save(tenancy);

        Room room = tenancy.getRoom();
        if (!tenancies.existsByRoom_IdAndStatusAndIdNot(room.getId(),
                TenancyStatus.ACTIVE, tenancy.getId())) {
            room.setOccupancyStatus(OccupancyStatus.AVAILABLE);
            rooms.save(room);
        }
        audit.log(user, "SETTLEMENT_COMPLETE", "Settlement", s.getId(),
                "tenancy=" + tenancyId);
        return toResponse(settlements.save(s));
    }

    @Transactional(readOnly = true)
    public SettlementResponse get(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return toResponse(settlements.findByTenancy_Id(tenancyId)
                .orElseThrow(access::notFound));
    }

    // ------------------------------------------------------------ helpers

    private Settlement pending(Long tenancyId) {
        Settlement s = settlements.findByTenancy_Id(tenancyId)
                .orElseThrow(access::notFound);
        if (s.getStatus() != SettlementStatus.PENDING) {
            throw conflict("Settlement is already completed");
        }
        return s;
    }

    private List<Invoice> openInvoices(Long tenancyId) {
        return invoices.findByTenancy_IdAndStatusInOrderByIdAsc(tenancyId,
                        EnumSet.of(InvoiceStatus.ISSUED,
                                InvoiceStatus.PARTIALLY_PAID))
                .stream().filter(Invoice::isOpen).toList();
    }

    private static BigDecimal sumOutstanding(List<Invoice> list) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Invoice i : list) {
            sum = sum.add(i.outstanding());
        }
        return sum;
    }

    private SettlementResponse toResponse(Settlement s) {
        Long tenancyId = s.getTenancy().getId();
        return new SettlementResponse(s.getId(), tenancyId,
                s.getSettlementInvoice().getId(), s.getMoveOutDate(),
                s.getTotalDue(), s.getDepositBalanceBefore(),
                s.getOffsetAmount(), s.getResult(), s.getRefundAmount(),
                s.getCollectAmount(), s.isRefundRecorded(), s.getStatus(),
                depositService.balance(s.getTenancy().getContract().getId()),
                paymentService.creditBalance(tenancyId), s.getCompletedAt());
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static ResponseStatusException conflict(String msg) {
        return new ResponseStatusException(HttpStatus.CONFLICT, msg);
    }
}
