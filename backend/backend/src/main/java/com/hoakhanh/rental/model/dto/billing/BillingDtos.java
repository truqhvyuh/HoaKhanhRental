package com.hoakhanh.rental.model.dto.billing;

import com.hoakhanh.rental.model.entity.billing.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

/** DTO cho nhom chuc nang chi so / hoa don / thanh toan (FR-28..FR-37). */
public final class BillingDtos {

    private BillingDtos() {
    }

    // ===================== dat coc / hop dong =====================

    public record CreateReservationRequest(
            @NotNull @DecimalMin(value = "0") BigDecimal depositAmount,
            LocalDate preferredMoveIn,
            String note
    ) {}

    public record ReservationResponse(
            Long id,
            Long roomId,
            String roomTitle,
            Long tenantId,
            String tenantName,
            Long landlordId,
            String landlordName,
            BigDecimal depositAmount,
            LocalDate preferredMoveIn,
            OffsetDateTime expiresAt,
            ReservationStatus status,
            ReservationDepositStatus depositStatus,
            Long contractId,
            String note,
            OffsetDateTime createdAt
    ) {
        public static ReservationResponse from(RoomReservation r) {
            return new ReservationResponse(
                    r.getId(), r.getRoom().getId(), r.getRoom().getTitle(),
                    r.getTenant().getId(), r.getTenant().getFullName(),
                    r.getLandlord().getId(), r.getLandlord().getFullName(),
                    r.getDepositAmount(), r.getPreferredMoveIn(), r.getExpiresAt(),
                    r.getStatus(), r.getDepositStatus(),
                    r.getContract() == null ? null : r.getContract().getId(),
                    r.getNote(), r.getCreatedAt());
        }
    }

    public record CreateContractRequest(
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal monthlyRent,
            @NotNull @DecimalMin(value = "0") BigDecimal depositAmount,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            LocalDate moveInDate,
            WaterMode waterMode,
            @Min(1) Integer occupantCount,
            @DecimalMin("0") BigDecimal initialElectricReading,
            @DecimalMin("0") BigDecimal initialWaterReading
    ) {}

    public record HandoverReadyRequest(String note) {}

    public record ConfirmRoomReceiptRequest(
            @NotNull Boolean received,
            String note
    ) {}

    public record ExtendContractRequest(
            @NotNull LocalDate endDate
    ) {}

    public record ContractResponse(
            Long id,
            Long roomId,
            String roomTitle,
            Long tenantId,
            String tenantName,
            BigDecimal monthlyRent,
            BigDecimal depositAmount,
            LocalDate signedDate,
            LocalDate startDate,
            LocalDate endDate,
            ContractStatus status
    ) {
        public static ContractResponse from(Contract c) {
            return new ContractResponse(
                    c.getId(), c.getRoom().getId(), c.getRoom().getTitle(),
                    c.getTenant().getId(), c.getTenant().getFullName(),
                    c.getMonthlyRent(), c.getDepositAmount(), c.getSignedDate(),
                    c.getStartDate(), c.getEndDate(), c.getStatus());
        }
    }

    // ===================== FR-28, FR-29, FR-30: chi so =====================

    public record CreateMeterReadingRequest(
            @NotNull YearMonth period,
            @NotNull @DecimalMin("0") BigDecimal electricEnd,
            @DecimalMin("0") BigDecimal waterEnd,
            String electricPhotoUrl,
            String waterPhotoUrl
    ) {}

    public record UpdateMeterReadingRequest(
            @NotNull @DecimalMin("0") BigDecimal electricEnd,
            @DecimalMin("0") BigDecimal waterEnd,
            String electricPhotoUrl,
            String waterPhotoUrl
    ) {}

    public record DisputeReadingRequest(@NotBlank String feedback) {}

    public record MeterReadingResponse(
            Long id,
            Long tenancyId,
            YearMonth period,
            BigDecimal electricStart,
            BigDecimal electricEnd,
            BigDecimal electricUsage,
            BigDecimal waterStart,
            BigDecimal waterEnd,
            BigDecimal waterUsage,
            String electricPhotoUrl,
            String waterPhotoUrl,
            ReadingStatus status,
            boolean locked,
            String tenantFeedback,
            OffsetDateTime tenantRespondedAt,
            OffsetDateTime lockedAt,
            Long lockedInvoiceId
    ) {
        public static MeterReadingResponse from(MeterReading r) {
            return new MeterReadingResponse(
                    r.getId(), r.getTenancy().getId(),
                    YearMonth.from(r.getPeriodMonth()),
                    r.getElectricStart(), r.getElectricEnd(), r.electricUsage(),
                    r.getWaterStart(), r.getWaterEnd(), r.waterUsage(),
                    r.getElectricPhotoUrl(), r.getWaterPhotoUrl(),
                    r.getStatus(), r.isLocked(),
                    r.getTenantFeedback(), r.getTenantRespondedAt(),
                    r.getLockedAt(), r.getLockedInvoiceId());
        }
    }

    // ===================== FR-33: hoa don =====================

    public record CreateMonthlyInvoiceRequest(@NotNull YearMonth period) {}

    public record InvoiceItemResponse(
            Long id,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal amount
    ) {
        public static InvoiceItemResponse from(InvoiceItem i) {
            return new InvoiceItemResponse(i.getId(), i.getDescription(),
                    i.getQuantity(), i.getUnitPrice(), i.getAmount());
        }
    }

    public record InvoiceResponse(
            Long id,
            Long tenancyId,
            InvoiceType type,
            YearMonth period,
            Long originalInvoiceId,
            LocalDate dueDate,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal outstanding,
            boolean overdue,
            InvoiceStatus status,
            String note,
            OffsetDateTime issuedAt,
            List<InvoiceItemResponse> items
    ) {
        public static InvoiceResponse from(Invoice i, LocalDate today) {
            boolean overdue = i.isOpen() && i.getDueDate() != null
                    && i.getDueDate().isBefore(today);
            return new InvoiceResponse(
                    i.getId(), i.getTenancy().getId(), i.getInvoiceType(),
                    i.getPeriodMonth() == null ? null
                            : YearMonth.from(i.getPeriodMonth()),
                    i.getOriginalInvoice() == null ? null
                            : i.getOriginalInvoice().getId(),
                    i.getDueDate(), i.getTotalAmount(), i.getPaidAmount(),
                    i.outstanding(), overdue, i.getStatus(), i.getNote(),
                    i.getIssuedAt(),
                    i.getItems().stream().map(InvoiceItemResponse::from).toList());
        }
    }

    // ===================== FR-34: thanh toan, cong no =====================

    public record RecordPaymentRequest(
            @NotNull PaymentType method,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            OffsetDateTime paidAt,
            String referenceNo,
            String note
    ) {}

    public record AllocateCreditRequest(
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount
    ) {}

    public record PaymentResponse(
            Long id,
            Long invoiceId,
            PaymentType type,
            BigDecimal amount,
            BigDecimal appliedAmount,
            BigDecimal overpaidAmount,
            OffsetDateTime paidAt,
            String referenceNo,
            String note,
            String status
    ) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getInvoice().getId(),
                    p.getPaymentType(), p.getAmount(), p.getAppliedAmount(),
                    p.getOverpaidAmount(), p.getPaidAt(), p.getReferenceNo(),
                    p.getNote(), p.getStatus());
        }
    }

    public record PaymentResultResponse(
            PaymentResponse payment,
            InvoiceResponse invoice,
            BigDecimal creditBalance
    ) {}

    public record DebtSummaryResponse(
            Long tenancyId,
            BigDecimal totalBilled,
            BigDecimal totalPaid,
            BigDecimal totalOutstanding,
            BigDecimal overdueOutstanding,
            BigDecimal creditBalance,
            List<InvoiceResponse> openInvoices
    ) {}

    // ===================== FR-35: phan anh, dieu chinh =====================

    public record RaiseDisputeRequest(
            @NotBlank String content,
            String evidenceUrl
    ) {}

    public record AdjustmentLine(
            @NotBlank String description,
            @NotNull BigDecimal amount   // duong = tang, am = giam
    ) {}

    public record ResolveDisputeRequest(
            @NotNull Boolean accepted,
            @NotBlank String note,
            List<@Valid AdjustmentLine> lines
    ) {}

    public record DisputeResponse(
            Long id,
            Long invoiceId,
            String content,
            String evidenceUrl,
            DisputeStatus status,
            String resolutionNote,
            Long adjustmentInvoiceId,
            OffsetDateTime createdAt,
            OffsetDateTime resolvedAt
    ) {
        public static DisputeResponse from(InvoiceDispute d) {
            return new DisputeResponse(d.getId(), d.getInvoice().getId(),
                    d.getContent(), d.getEvidenceUrl(), d.getStatus(),
                    d.getResolutionNote(),
                    d.getAdjustmentInvoice() == null ? null
                            : d.getAdjustmentInvoice().getId(),
                    d.getCreatedAt(), d.getResolvedAt());
        }
    }

    // ===================== FR-36: tien coc =====================

    public record DepositTxRequest(
            @NotNull DepositTxType type,
            DepositEffect effect,         // chi bat buoc voi ADJUSTMENT
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            Long invoiceId,               // bat buoc voi OFFSET
            String referenceNo,
            String note
    ) {}

    public record DepositTxResponse(
            Long id,
            DepositTxType type,
            DepositEffect effect,
            BigDecimal amount,
            Long invoiceId,
            Long paymentId,
            String referenceNo,
            String note,
            String status,
            OffsetDateTime createdAt
    ) {
        public static DepositTxResponse from(DepositTransaction t) {
            return new DepositTxResponse(t.getId(), t.getTxType(), t.getEffect(),
                    t.getAmount(),
                    t.getInvoice() == null ? null : t.getInvoice().getId(),
                    t.getPayment() == null ? null : t.getPayment().getId(),
                    t.getReferenceNo(), t.getNote(), t.getStatus(),
                    t.getCreatedAt());
        }
    }

    public record DepositLedgerResponse(
            Long contractId,
            BigDecimal agreedDeposit,
            BigDecimal totalReceived,
            BigDecimal balance,
            List<DepositTxResponse> transactions
    ) {}

    // ===================== FR-37: quyet toan =====================

    public record DeductionLine(
            @NotBlank String description,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount
    ) {}

    public record CreateSettlementRequest(
            @NotNull LocalDate moveOutDate,
            @DecimalMin("0") BigDecimal electricEnd,
            @DecimalMin("0") BigDecimal waterEnd,
            String electricPhotoUrl,
            String waterPhotoUrl,
            List<@Valid DeductionLine> deductions
    ) {}

    public record SettlementResponse(
            Long id,
            Long tenancyId,
            Long settlementInvoiceId,
            LocalDate moveOutDate,
            BigDecimal totalDue,
            BigDecimal depositBalanceBefore,
            BigDecimal offsetAmount,
            SettlementResult result,
            BigDecimal refundAmount,
            BigDecimal collectAmount,
            boolean refundRecorded,
            SettlementStatus status,
            BigDecimal depositBalanceNow,
            BigDecimal creditBalance,
            OffsetDateTime completedAt
    ) {}
}
