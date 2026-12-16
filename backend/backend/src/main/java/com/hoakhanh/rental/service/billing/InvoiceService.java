package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.InvoiceRepository;
import com.hoakhanh.rental.model.repository.billing.MeterReadingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

/** FR-33: lap, chot hoa don thang. */
@Service
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final MeterReadingRepository readings;
    private final ParkingChargeCalculator parkingCharges;
    private final InvoiceCalculator calculator;
    private final MeterReadingService meterReadingService;
    private final BillingAccess access;
    private final AuditService audit;
    private final int dueDays;

    public InvoiceService(InvoiceRepository invoices,
                          MeterReadingRepository readings,
                          ParkingChargeCalculator parkingCharges,
                          InvoiceCalculator calculator,
                          MeterReadingService meterReadingService,
                          BillingAccess access, AuditService audit,
                          @Value("${app.billing.due-days:7}") int dueDays) {
        this.invoices = invoices;
        this.readings = readings;
        this.parkingCharges = parkingCharges;
        this.calculator = calculator;
        this.meterReadingService = meterReadingService;
        this.access = access;
        this.audit = audit;
        this.dueDays = dueDays;
    }

    /** Lap hoa don nhap tu chi so cua ky, don gia hieu luc va thong tin hop dong. */
    @Transactional
    public InvoiceResponse createMonthlyDraft(Long tenancyId,
                                              CreateMonthlyInvoiceRequest req,
                                              Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyId, user);
        if (tenancy.getStatus() != TenancyStatus.ACTIVE) {
            throw conflict("Tenancy is not active");
        }
        YearMonth period = req.period();
        LocalDate periodStart = period.atDay(1);

        if (invoices.findFirstByTenancy_IdAndInvoiceTypeAndPeriodMonthAndStatusNot(
                tenancyId, InvoiceType.MONTHLY, periodStart,
                InvoiceStatus.CANCELLED).isPresent()) {
            throw conflict("An invoice already exists for this period");
        }
        MeterReading reading = readings
                .findByTenancy_IdAndPeriodMonth(tenancyId, periodStart)
                .orElseThrow(() -> conflict("Meter reading is missing for this period"));
        if (reading.getStatus() == ReadingStatus.DISPUTED) {
            throw conflict("Meter reading is disputed by the tenant");
        }
        if (reading.isLocked()) {
            throw conflict("Meter reading is already locked by another invoice");
        }

        List<InvoiceCalculator.Charge> charges = new java.util.ArrayList<>(
                calculator.charges(tenancy, reading, periodStart, period.atEndOfMonth()));
        charges.addAll(parkingCharges.charges(
                tenancyId, period, period.atEndOfMonth()));

        Invoice invoice = new Invoice();
        invoice.setTenancy(tenancy);
        invoice.setInvoiceType(InvoiceType.MONTHLY);
        invoice.setPeriodMonth(periodStart);
        invoice.setMeterReading(reading);
        invoice.setCreatedBy(user);
        addCharges(invoice, charges);
        Invoice saved = invoices.save(invoice);
        audit.log(user, "INVOICE_DRAFT", "Invoice", saved.getId(),
                "period=" + period + ", total=" + saved.getTotalAmount());
        return InvoiceResponse.from(saved, BillingTime.today());
    }

    /** Chot hoa don: dat han thanh toan, khoa chi so cua ky. */
    @Transactional
    public InvoiceResponse issue(Long invoiceId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.lockForManager(tenancyIdOf(invoiceId), user);
        Invoice invoice = load(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw conflict("Only a draft invoice can be issued");
        }
        if (invoice.getInvoiceType() != InvoiceType.MONTHLY) {
            throw conflict("Only monthly invoices are issued here");
        }
        MeterReading reading = invoice.getMeterReading();
        if (reading == null || reading.isLocked()
                || reading.getStatus() == ReadingStatus.DISPUTED) {
            throw conflict("Meter reading is not in a state that can be billed");
        }
        for (InvoiceItem item : invoice.getItems()) {
            if (item.getUnitPrice().signum() < 0) {
                throw conflict("Invoice contains an invalid price");
            }
        }
        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssuedAt(OffsetDateTime.now());
        invoice.setDueDate(BillingTime.today().plusDays(dueDays));
        invoice.refreshPaymentStatus();
        Invoice saved = invoices.save(invoice);
        meterReadingService.lock(reading, saved.getId());
        audit.log(user, "INVOICE_ISSUE", "Invoice", saved.getId(),
                "total=" + saved.getTotalAmount() + ", due=" + saved.getDueDate());
        return InvoiceResponse.from(saved, BillingTime.today());
    }

    /** Huy hoa don nhap (hoa don da chot khong huy, chi dieu chinh qua FR-35). */
    @Transactional
    public InvoiceResponse cancelDraft(Long invoiceId, Jwt jwt) {
        User user = access.currentUser(jwt);
        access.lockForManager(tenancyIdOf(invoiceId), user);
        Invoice invoice = load(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw conflict("Only a draft invoice can be cancelled");
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        audit.log(user, "INVOICE_CANCEL_DRAFT", "Invoice", invoice.getId(), null);
        return InvoiceResponse.from(invoices.save(invoice), BillingTime.today());
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(Long invoiceId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.readable(tenancyIdOf(invoiceId), user);
        Invoice invoice = load(invoiceId);
        if (!access.manages(user, tenancy)
                && !PaymentService.isVisibleToTenant(invoice)) {
            throw access.notFound();
        }
        return InvoiceResponse.from(invoice, BillingTime.today());
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list(Long tenancyId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.readable(tenancyId, user);
        boolean manager = access.manages(user, tenancy);
        LocalDate today = BillingTime.today();
        return invoices.findByTenancy_IdOrderByIdDesc(tenancyId).stream()
                .filter(i -> manager || PaymentService.isVisibleToTenant(i))
                .map(i -> InvoiceResponse.from(i, today)).toList();
    }

    // ------------------------------------------------------------ helpers

    /** Them cac dong phi va cap nhat tong tien. */
    static void addCharges(Invoice invoice,
                           List<InvoiceCalculator.Charge> charges) {
        BigDecimal total = BigDecimal.ZERO;
        for (InvoiceCalculator.Charge c : charges) {
            InvoiceItem item = new InvoiceItem();
            item.setDescription(c.description());
            item.setQuantity(c.quantity());
            item.setUnitPrice(c.unitPrice());
            item.setAmount(c.amount());
            item.setServicePrice(c.servicePrice());
            invoice.addItem(item);
            total = total.add(c.amount());
        }
        invoice.setTotalAmount(total);
    }

    private Invoice load(Long id) {
        return invoices.findById(id).orElseThrow(access::notFound);
    }

    private Long tenancyIdOf(Long invoiceId) {
        return invoices.findTenancyId(invoiceId).orElseThrow(access::notFound);
    }

    private static ResponseStatusException conflict(String msg) {
        return new ResponseStatusException(HttpStatus.CONFLICT, msg);
    }
}
