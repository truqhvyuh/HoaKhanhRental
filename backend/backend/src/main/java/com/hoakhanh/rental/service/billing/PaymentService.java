package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.InvoiceRepository;
import com.hoakhanh.rental.model.repository.billing.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** FR-34: ghi nhan thanh toan thu cong / chuyen khoan va theo doi cong no. */
@Service
public class PaymentService {

    private static final Set<PaymentType> MANUAL_METHODS =
            EnumSet.of(PaymentType.CASH, PaymentType.BANK_TRANSFER);

    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final BillingAccess access;
    private final AuditService audit;

    public PaymentService(PaymentRepository payments,
                          InvoiceRepository invoices,
                          BillingAccess access, AuditService audit) {
        this.payments = payments;
        this.invoices = invoices;
        this.access = access;
        this.audit = audit;
    }

    /** Ghi nhan so tien thuc nhan; phan vuot qua so con no thanh so du. */
    @Transactional
    public PaymentResultResponse record(Long invoiceId,
                                        RecordPaymentRequest req, Jwt jwt) {
        if (!MANUAL_METHODS.contains(req.method())) {
            throw bad("Method must be CASH or BANK_TRANSFER");
        }
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyIdOf(invoiceId), user);
        Invoice invoice = openInvoice(invoiceId);

        BigDecimal amount = req.amount();
        BigDecimal applied = amount.min(invoice.outstanding());
        BigDecimal overpaid = amount.subtract(applied);

        Payment p = recordApplication(invoice, req.method(), amount, applied,
                overpaid, req.paidAt() == null ? OffsetDateTime.now() : req.paidAt(),
                req.referenceNo(), req.note(), user);
        audit.log(user, "PAYMENT_RECORD", "Payment", p.getId(),
                "invoice=" + invoiceId + ", amount=" + amount
                        + ", applied=" + applied + ", overpaid=" + overpaid);
        return result(p, invoice, tenancy);
    }

    /** Dung so du nop thua de tra hoa don. Khong vuot so du, khong vuot no. */
    @Transactional
    public PaymentResultResponse allocateCredit(Long invoiceId,
                                                AllocateCreditRequest req,
                                                Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyIdOf(invoiceId), user);
        Invoice invoice = openInvoice(invoiceId);

        BigDecimal credit = payments.creditBalance(tenancy.getId());
        if (req.amount().compareTo(credit) > 0) {
            throw bad("Amount exceeds available credit balance (" + credit + ")");
        }
        if (req.amount().compareTo(invoice.outstanding()) > 0) {
            throw bad("Amount exceeds invoice outstanding ("
                    + invoice.outstanding() + ")");
        }
        Payment p = recordApplication(invoice, PaymentType.CREDIT_ALLOCATION,
                req.amount(), req.amount(), BigDecimal.ZERO,
                OffsetDateTime.now(), null, "Apply credit balance", user);
        audit.log(user, "CREDIT_ALLOCATE", "Payment", p.getId(),
                "invoice=" + invoiceId + ", amount=" + req.amount());
        return result(p, invoice, tenancy);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listForInvoice(Long invoiceId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.readable(tenancyIdOf(invoiceId), user);
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(access::notFound);
        if (!access.manages(user, tenancy) && !isVisibleToTenant(invoice)) {
            throw access.notFound();
        }
        return payments.findByInvoice_IdOrderByIdAsc(invoiceId).stream()
                .map(PaymentResponse::from).toList();
    }

    /** Tong hop cong no cua mot luot thue. */
    @Transactional(readOnly = true)
    public DebtSummaryResponse debt(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        LocalDate today = BillingTime.today();

        List<Invoice> list = invoices.findByTenancy_IdAndStatusInOrderByIdAsc(
                tenancyId, EnumSet.of(InvoiceStatus.ISSUED,
                        InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.PAID));

        BigDecimal billed = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal outstanding = BigDecimal.ZERO;
        BigDecimal overdue = BigDecimal.ZERO;
        for (Invoice i : list) {
            if (i.getTotalAmount().signum() > 0) {
                billed = billed.add(i.getTotalAmount());
            }
            paid = paid.add(i.getPaidAmount());
            outstanding = outstanding.add(i.outstanding());
            if (i.isOpen() && i.getDueDate() != null
                    && i.getDueDate().isBefore(today)) {
                overdue = overdue.add(i.outstanding());
            }
        }
        List<InvoiceResponse> open = list.stream().filter(Invoice::isOpen)
                .map(i -> InvoiceResponse.from(i, today)).toList();
        return new DebtSummaryResponse(tenancyId, billed, paid, outstanding,
                overdue, payments.creditBalance(tenancyId), open);
    }

    // ------------------------------------------------------------ shared

    /**
     * Luu mot ban ghi ap tien vao hoa don va cap nhat so da thu / trang thai.
     * Dung chung cho thu tien, dung so du, doi tru coc, dieu chinh giam.
     * Nguoi goi phai da khoa luot thue.
     */
    @Transactional
    public Payment recordApplication(Invoice invoice, PaymentType type,
                                     BigDecimal amount, BigDecimal applied,
                                     BigDecimal overpaid, OffsetDateTime paidAt,
                                     String referenceNo, String note, User by) {
        Payment p = new Payment();
        p.setInvoice(invoice);
        p.setPaymentType(type);
        p.setAmount(amount);
        p.setAppliedAmount(applied);
        p.setOverpaidAmount(overpaid);
        p.setPaidAt(paidAt);
        p.setReferenceNo(referenceNo);
        p.setNote(note);
        p.setCreatedBy(by);
        Payment saved = payments.save(p);

        invoice.setPaidAmount(invoice.getPaidAmount().add(applied));
        invoice.refreshPaymentStatus();
        invoices.save(invoice);
        return saved;
    }

    public BigDecimal creditBalance(Long tenancyId) {
        return payments.creditBalance(tenancyId);
    }

    private Invoice openInvoice(Long invoiceId) {
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(access::notFound);
        if (!invoice.isOpen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Invoice is not open for payment (status "
                            + invoice.getStatus() + ")");
        }
        return invoice;
    }

    private PaymentResultResponse result(Payment p, Invoice invoice,
                                         Tenancy tenancy) {
        return new PaymentResultResponse(PaymentResponse.from(p),
                InvoiceResponse.from(invoice, BillingTime.today()),
                payments.creditBalance(tenancy.getId()));
    }

    private Long tenancyIdOf(Long invoiceId) {
        return invoices.findTenancyId(invoiceId).orElseThrow(access::notFound);
    }

    static boolean isVisibleToTenant(Invoice i) {
        return i.getStatus() != InvoiceStatus.DRAFT
                && i.getStatus() != InvoiceStatus.CANCELLED;
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
}
