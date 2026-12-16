package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.InvoiceDisputeRepository;
import com.hoakhanh.rental.model.repository.billing.InvoiceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** FR-35: tiep nhan phan anh hoa don va lap hoa don dieu chinh. */
@Service
public class InvoiceDisputeService {

    private static final Set<InvoiceStatus> DISPUTABLE = EnumSet.of(
            InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID,
            InvoiceStatus.PAID);

    private final InvoiceDisputeRepository disputes;
    private final InvoiceRepository invoices;
    private final PaymentService paymentService;
    private final BillingAccess access;
    private final AuditService audit;
    private final int dueDays;

    public InvoiceDisputeService(InvoiceDisputeRepository disputes,
                                 InvoiceRepository invoices,
                                 PaymentService paymentService,
                                 BillingAccess access, AuditService audit,
                                 @Value("${app.billing.due-days:7}") int dueDays) {
        this.disputes = disputes;
        this.invoices = invoices;
        this.paymentService = paymentService;
        this.access = access;
        this.audit = audit;
        this.dueDays = dueDays;
    }

    /** Nguoi thue gui phan anh ve hoa don da chot cua minh. */
    @Transactional
    public DisputeResponse raise(Long invoiceId, RaiseDisputeRequest req,
                                 Jwt jwt) {
        User user = access.currentUser(jwt);
        access.lockForTenant(tenancyIdOf(invoiceId), user);
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(access::notFound);

        if (invoice.getInvoiceType() == InvoiceType.ADJUSTMENT) {
            throw conflict("An adjustment invoice cannot be disputed; "
                    + "dispute the original invoice");
        }
        if (!DISPUTABLE.contains(invoice.getStatus())) {
            throw conflict("Invoice is not issued yet");
        }
        if (disputes.existsByInvoice_IdAndStatus(invoiceId, DisputeStatus.OPEN)) {
            throw conflict("A dispute for this invoice is already being processed");
        }
        InvoiceDispute d = new InvoiceDispute();
        d.setInvoice(invoice);
        d.setRaisedBy(user);
        d.setContent(req.content().trim());
        d.setEvidenceUrl(req.evidenceUrl());
        InvoiceDispute saved = disputes.save(d);
        audit.log(user, "INVOICE_DISPUTE_RAISE", "InvoiceDispute",
                saved.getId(), "invoice=" + invoiceId);
        return DisputeResponse.from(saved);
    }

    /**
     * Quan ly xu ly phan anh. Neu chap nhan: lap hoa don dieu chinh lien ket
     * hoa don goc (tang hoac giam), khong ghi de hoa don da chot.
     */
    @Transactional
    public DisputeResponse resolve(Long disputeId, ResolveDisputeRequest req,
                                   Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(
                disputes.findTenancyId(disputeId).orElseThrow(access::notFound),
                user);
        InvoiceDispute d = disputes.findById(disputeId)
                .orElseThrow(access::notFound);
        if (d.getStatus() != DisputeStatus.OPEN) {
            throw conflict("Dispute is already resolved");
        }
        d.setResolutionNote(req.note().trim());
        d.setResolvedBy(user);
        d.setResolvedAt(OffsetDateTime.now());

        if (!req.accepted()) {
            d.setStatus(DisputeStatus.REJECTED);
            audit.log(user, "INVOICE_DISPUTE_REJECT", "InvoiceDispute",
                    d.getId(), d.getResolutionNote());
            return DisputeResponse.from(disputes.save(d));
        }

        List<AdjustmentLine> lines = req.lines();
        if (lines == null || lines.isEmpty()) {
            throw bad("Adjustment lines are required when accepting a dispute");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (AdjustmentLine line : lines) {
            if (line.amount().signum() == 0) {
                throw bad("Adjustment line amount must not be zero");
            }
            total = total.add(line.amount());
        }
        if (total.signum() == 0) {
            throw bad("Adjustment total must not be zero");
        }

        Invoice original = d.getInvoice();
        Invoice adj = new Invoice();
        adj.setTenancy(tenancy);
        adj.setInvoiceType(InvoiceType.ADJUSTMENT);
        adj.setOriginalInvoice(original);
        adj.setPeriodMonth(original.getPeriodMonth());
        adj.setCreatedBy(user);
        adj.setNote(d.getResolutionNote());
        adj.setStatus(InvoiceStatus.ISSUED);
        adj.setIssuedAt(OffsetDateTime.now());
        for (AdjustmentLine line : lines) {
            InvoiceItem item = new InvoiceItem();
            item.setDescription(line.description().trim());
            item.setQuantity(BigDecimal.ONE);
            item.setUnitPrice(line.amount());
            item.setAmount(line.amount());
            adj.addItem(item);
        }
        adj.setTotalAmount(total);

        if (total.signum() > 0) {
            // Dieu chinh tang: mot khoan phai thu moi, lien ket hoa don goc.
            adj.setDueDate(BillingTime.today().plusDays(dueDays));
            adj.refreshPaymentStatus();
            Invoice savedAdj = invoices.save(adj);
            d.setAdjustmentInvoice(savedAdj);
        } else {
            // Dieu chinh giam: tru vao so con no cua hoa don goc,
            // phan con lai thanh so du cua nguoi thue.
            adj.refreshPaymentStatus();      // total am -> coi nhu da tat toan
            Invoice savedAdj = invoices.save(adj);
            d.setAdjustmentInvoice(savedAdj);

            BigDecimal reduction = total.negate();
            BigDecimal applied = reduction.min(original.outstanding());
            BigDecimal overpaid = reduction.subtract(applied);
            paymentService.recordApplication(original, PaymentType.ADJUSTMENT,
                    reduction, applied, overpaid, OffsetDateTime.now(), null,
                    "Adjustment invoice #" + savedAdj.getId(), user);
        }
        d.setStatus(DisputeStatus.ACCEPTED);
        InvoiceDispute saved = disputes.save(d);
        audit.log(user, "INVOICE_ADJUSTMENT_CREATE", "Invoice",
                d.getAdjustmentInvoice().getId(),
                "original=" + original.getId() + ", dispute=" + d.getId()
                        + ", total=" + total);
        return DisputeResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DisputeResponse> listForTenancy(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyId, user);
        return disputes.findByInvoice_Tenancy_IdOrderByIdDesc(tenancyId)
                .stream().map(DisputeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DisputeResponse> listForInvoice(Long invoiceId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.readable(tenancyIdOf(invoiceId), user);
        return disputes.findByInvoice_IdOrderByIdDesc(invoiceId)
                .stream().map(DisputeResponse::from).toList();
    }

    private Long tenancyIdOf(Long invoiceId) {
        return invoices.findTenancyId(invoiceId).orElseThrow(access::notFound);
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static ResponseStatusException conflict(String msg) {
        return new ResponseStatusException(HttpStatus.CONFLICT, msg);
    }
}
