package com.hoakhanh.rental.service.billing;

import com.hoakhanh.rental.model.dto.billing.BillingDtos.*;
import com.hoakhanh.rental.model.entity.billing.*;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.repository.billing.DepositTransactionRepository;
import com.hoakhanh.rental.model.repository.billing.InvoiceRepository;
import com.hoakhanh.rental.model.repository.billing.TenancyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * FR-36: so giao dich tien coc cua hop dong (thu, chuyen, doi tru, dieu chinh).
 * Tien coc tach khoi cac lan thanh toan; moi khoan doi tru phai gan hoa don.
 * Hoan coc (REFUND) chi duoc ghi qua quyet toan FR-37.
 */
@Service
public class DepositService {

    private final DepositTransactionRepository deposits;
    private final TenancyRepository tenancies;
    private final InvoiceRepository invoices;
    private final PaymentService paymentService;
    private final BillingAccess access;
    private final AuditService audit;

    public DepositService(DepositTransactionRepository deposits,
                          TenancyRepository tenancies,
                          InvoiceRepository invoices,
                          PaymentService paymentService,
                          BillingAccess access, AuditService audit) {
        this.deposits = deposits;
        this.tenancies = tenancies;
        this.invoices = invoices;
        this.paymentService = paymentService;
        this.access = access;
        this.audit = audit;
    }

    @Transactional
    public DepositTxResponse record(Long contractId, DepositTxRequest req,
                                    Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.lockForManager(tenancyIdOf(contractId), user);
        Contract contract = tenancy.getContract();
        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw conflict("Contract is not active");
        }
        BigDecimal amount = req.amount();
        BigDecimal balance = deposits.balance(contractId);

        DepositTransaction tx = new DepositTransaction();
        tx.setContract(contract);
        tx.setAmount(amount);
        tx.setTxType(req.type());
        tx.setReferenceNo(req.referenceNo());
        tx.setNote(req.note());
        tx.setCreatedBy(user);

        switch (req.type()) {
            case RECEIPT, TRANSFER -> {
                BigDecimal received = deposits.totalReceived(contractId);
                if (received.add(amount).compareTo(contract.getDepositAmount()) > 0) {
                    throw conflict("Deposit received would exceed the agreed deposit ("
                            + contract.getDepositAmount() + ")");
                }
                tx.setEffect(DepositEffect.CREDIT);
            }
            case ADJUSTMENT -> {
                if (req.effect() == null) {
                    throw bad("Effect (CREDIT or DEBIT) is required for an adjustment");
                }
                if (req.note() == null || req.note().isBlank()) {
                    throw bad("A note is required for a deposit adjustment");
                }
                if (req.effect() == DepositEffect.DEBIT
                        && amount.compareTo(balance) > 0) {
                    throw conflict("Adjustment exceeds the remaining deposit ("
                            + balance + ")");
                }
                tx.setEffect(req.effect());
            }
            case OFFSET -> {
                if (req.invoiceId() == null) {
                    throw bad("An offset must be linked to an invoice");
                }
                Invoice invoice = invoices.findById(req.invoiceId())
                        .orElseThrow(() -> bad("Invoice not found"));
                DepositTransaction saved = applyOffset(tenancy, invoice, amount,
                        user, req.note());
                return DepositTxResponse.from(saved);
            }
            case REFUND -> throw bad("A refund is recorded through the "
                    + "settlement process (FR-37)");
        }
        DepositTransaction saved = deposits.save(tx);
        audit.log(user, "DEPOSIT_" + req.type(), "DepositTransaction",
                saved.getId(), "contract=" + contractId + ", amount=" + amount
                        + ", effect=" + saved.getEffect());
        return DepositTxResponse.from(saved);
    }

    /** Doi tru coc vao hoa don (dung lai trong FR-37). Da khoa luot thue. */
    @Transactional
    public DepositTransaction applyOffset(Tenancy tenancy, Invoice invoice,
                                          BigDecimal amount, User by,
                                          String note) {
        Contract contract = tenancy.getContract();
        if (!invoice.getTenancy().getId().equals(tenancy.getId())) {
            throw bad("Invoice does not belong to this contract");
        }
        if (!invoice.isOpen()) {
            throw conflict("Invoice is not open (status "
                    + invoice.getStatus() + ")");
        }
        if (amount.compareTo(invoice.outstanding()) > 0) {
            throw conflict("Offset exceeds the invoice outstanding ("
                    + invoice.outstanding() + ")");
        }
        BigDecimal balance = deposits.balance(contract.getId());
        if (amount.compareTo(balance) > 0) {
            throw conflict("Offset exceeds the remaining deposit (" + balance + ")");
        }
        Payment payment = paymentService.recordApplication(invoice,
                PaymentType.DEPOSIT_OFFSET, amount, amount, BigDecimal.ZERO,
                OffsetDateTime.now(), null,
                note == null ? "Deposit offset" : note, by);

        DepositTransaction tx = new DepositTransaction();
        tx.setContract(contract);
        tx.setTxType(DepositTxType.OFFSET);
        tx.setEffect(DepositEffect.DEBIT);
        tx.setAmount(amount);
        tx.setInvoice(invoice);
        tx.setPayment(payment);
        tx.setNote(note);
        tx.setCreatedBy(by);
        DepositTransaction saved = deposits.save(tx);
        audit.log(by, "DEPOSIT_OFFSET", "DepositTransaction", saved.getId(),
                "contract=" + contract.getId() + ", invoice=" + invoice.getId()
                        + ", amount=" + amount);
        return saved;
    }

    /** Ghi hoan coc (chi goi tu FR-37, da khoa luot thue). */
    @Transactional
    public DepositTransaction recordRefund(Tenancy tenancy, BigDecimal amount,
                                           User by) {
        Contract contract = tenancy.getContract();
        BigDecimal balance = deposits.balance(contract.getId());
        if (amount.compareTo(balance) > 0) {
            throw conflict("Refund exceeds the remaining deposit (" + balance + ")");
        }
        DepositTransaction tx = new DepositTransaction();
        tx.setContract(contract);
        tx.setTxType(DepositTxType.REFUND);
        tx.setEffect(DepositEffect.DEBIT);
        tx.setAmount(amount);
        tx.setNote("Deposit refund at settlement");
        tx.setCreatedBy(by);
        DepositTransaction saved = deposits.save(tx);
        audit.log(by, "DEPOSIT_REFUND", "DepositTransaction", saved.getId(),
                "contract=" + contract.getId() + ", amount=" + amount);
        return saved;
    }

    public BigDecimal balance(Long contractId) {
        return deposits.balance(contractId);
    }

    @Transactional(readOnly = true)
    public DepositLedgerResponse ledger(Long contractId, Jwt jwt) {
        User user = access.currentUser(jwt);
        Tenancy tenancy = access.readable(tenancyIdOf(contractId), user);
        return new DepositLedgerResponse(contractId,
                tenancy.getContract().getDepositAmount(),
                deposits.totalReceived(contractId),
                deposits.balance(contractId),
                deposits.findByContract_IdOrderByIdAsc(contractId).stream()
                        .map(DepositTxResponse::from).toList());
    }

    private Long tenancyIdOf(Long contractId) {
        return tenancies.findIdByContractId(contractId)
                .orElseThrow(access::notFound);
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static ResponseStatusException conflict(String msg) {
        return new ResponseStatusException(HttpStatus.CONFLICT, msg);
    }
}
