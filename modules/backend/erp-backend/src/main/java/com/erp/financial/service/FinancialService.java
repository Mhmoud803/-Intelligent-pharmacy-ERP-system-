package com.erp.financial.service;

import com.erp.financial.dto.*;
import com.erp.financial.entity.*;
import com.erp.financial.repository.*;
import com.erp.inventory.entity.SaleTransaction;
import com.erp.inventory.enums.PaymentMethod;
import com.erp.inventory.repository.SaleTransactionRepository;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class FinancialService {

    private final FinanceBankAccountRepository bankAccountRepository;
    private final FinancePayableInvoiceRepository payableRepository;
    private final FinanceReceivableInvoiceRepository receivableRepository;
    private final FinancePaymentRepository paymentRepository;
    private final GlAccountRepository glAccountRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SaleTransactionRepository saleTransactionRepository;
    private final SupplierRepository supplierRepository;

    public FinancialService(
            FinanceBankAccountRepository bankAccountRepository,
            FinancePayableInvoiceRepository payableRepository,
            FinanceReceivableInvoiceRepository receivableRepository,
            FinancePaymentRepository paymentRepository,
            GlAccountRepository glAccountRepository,
            JournalEntryRepository journalEntryRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            SaleTransactionRepository saleTransactionRepository,
            SupplierRepository supplierRepository
    ) {
        this.bankAccountRepository = bankAccountRepository;
        this.payableRepository = payableRepository;
        this.receivableRepository = receivableRepository;
        this.paymentRepository = paymentRepository;
        this.glAccountRepository = glAccountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.saleTransactionRepository = saleTransactionRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public FinancialWorkspaceDto getWorkspace() {
        syncOperationalDocuments();
        return new FinancialWorkspaceDto(
                buildDashboard(),
                listBanks(),
                listPayables(),
                listReceivables(),
                listAccounts(),
                listJournalEntries()
        );
    }

    @Transactional
    public FinancialDashboardDto getDashboard() {
        syncOperationalDocuments();
        return buildDashboard();
    }

    @Transactional(readOnly = true)
    public PeriodKpiDto getPeriodKpi(String period) {
        LocalDate from = switch (period == null ? "month" : period.toLowerCase()) {
            case "day"  -> LocalDate.now();
            case "week" -> LocalDate.now().minusDays(6);
            default     -> LocalDate.now().withDayOfMonth(1);
        };

        // --- Sales & COGS ---
        List<SaleTransaction> sales = saleTransactionRepository.findAll().stream()
                .filter(s -> !s.getTransactionTimestamp().toLocalDate().isBefore(from))
                .sorted(java.util.Comparator.comparing(SaleTransaction::getTransactionTimestamp).reversed())
                .toList();

        BigDecimal totalSales = sales.stream()
                .map(SaleTransaction::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCogs = sales.stream()
                .flatMap(s -> s.getItems().stream())
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantitySold())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // --- Purchases (payable invoices in period) ---
        BigDecimal totalPurchases = payableRepository.findAll().stream()
                .filter(inv -> !inv.getIssueDate().isBefore(from))
                .map(FinancePayableInvoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netIncome = totalSales.subtract(totalCogs).subtract(totalPurchases);

        // --- Drill-down invoices list ---
        List<SaleInvoiceSummaryDto> invoices = sales.stream()
                .map(s -> {
                    List<SaleInvoiceLineDto> lines = s.getItems().stream()
                            .map(item -> new SaleInvoiceLineDto(
                                    item.getProduct() != null ? item.getProduct().getName() : "—",
                                    item.getQuantitySold(),
                                    item.getUnitPrice(),
                                    item.getLineTotal()
                            ))
                            .toList();
                    return new SaleInvoiceSummaryDto(
                            s.getId(),
                            "POS-" + s.getId(),
                            s.getTransactionTimestamp().toLocalDate(),
                            s.getPaymentMethod() != null ? s.getPaymentMethod().name() : "CASH",
                            s.getItems().size(),
                            s.getTotalAmount(),
                            s.getNetAmount(),
                            lines
                    );
                })
                .toList();

        return new PeriodKpiDto(period == null ? "month" : period.toLowerCase(),
                totalSales, totalCogs, totalPurchases, netIncome, invoices);
    }

    @Transactional(readOnly = true)
    public List<FinanceBankAccountDto> listBanks() {
        return bankAccountRepository.findAll().stream()
                .sorted(Comparator.comparing(FinanceBankAccount::getBankName))
                .map(this::toBankDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FinanceInvoiceDto> listPayables() {
        return payableRepository.findAll().stream()
                .sorted(Comparator.comparing(FinancePayableInvoice::getDueDate))
                .map(this::toPayableDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FinanceInvoiceDto> listReceivables() {
        return receivableRepository.findAll().stream()
                .sorted(Comparator.comparing(FinanceReceivableInvoice::getDueDate))
                .map(this::toReceivableDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GlAccountDto> listAccounts() {
        return glAccountRepository.findAll().stream()
                .sorted(Comparator.comparing(GlAccount::getAccountCode))
                .map(account -> new GlAccountDto(
                        account.getId(),
                        account.getAccountCode(),
                        account.getAccountName(),
                        account.getAccountCategory(),
                        account.isAllowPosting(),
                        account.isActive()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JournalEntryDto> listJournalEntries() {
        return journalEntryRepository.findAll().stream()
                .sorted(Comparator.comparing(JournalEntry::getEntryDate).reversed()
                        .thenComparing(JournalEntry::getId, Comparator.reverseOrder()))
                .map(this::toJournalEntryDto)
                .toList();
    }

    @Transactional
    public FinanceBankAccountDto createBankAccount(CreateBankAccountRequest request) {
        FinanceBankAccount bank = new FinanceBankAccount();
        bank.setBankName(request.bankName());
        bank.setAccountName(request.accountName());
        bank.setAccountNumber(request.accountNumber());
        bank.setIban(request.iban());
        bank.setCurrencyCode(request.currencyCode() == null || request.currencyCode().isBlank() ? "EGP" : request.currencyCode());
        bank.setCurrentBalance(request.openingBalance());
        bank.setAvailableBalance(request.openingBalance());
        bank.setLastReconciledAt(java.time.LocalDateTime.now());
        return toBankDto(bankAccountRepository.save(bank));
    }

    @Transactional
    public FinanceInvoiceDto registerPayablePayment(Long invoiceId, CreatePaymentRequest request) {
        FinancePayableInvoice invoice = payableRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Payable invoice not found: " + invoiceId));
        FinanceBankAccount bank = bankAccountRepository.findById(request.bankAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found: " + request.bankAccountId()));

        applyOutgoingPayment(invoice, bank, request);
        ensurePaymentJournal(
                "PAYABLE_PAYMENT",
                invoice.getId(),
                request.paymentDate(),
                "Supplier payment " + invoice.getDocumentNumber(),
                request.amount(),
                "2110",
                "1120"
        );
        return toPayableDto(invoice);
    }

    @Transactional
    public FinanceInvoiceDto registerReceivablePayment(Long invoiceId, CreatePaymentRequest request) {
        FinanceReceivableInvoice invoice = receivableRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Receivable invoice not found: " + invoiceId));
        FinanceBankAccount bank = bankAccountRepository.findById(request.bankAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found: " + request.bankAccountId()));

        applyIncomingPayment(invoice, bank, request);
        ensurePaymentJournal(
                "RECEIVABLE_PAYMENT",
                invoice.getId(),
                request.paymentDate(),
                "Customer collection " + invoice.getDocumentNumber(),
                request.amount(),
                "1120",
                "1130"
        );
        return toReceivableDto(invoice);
    }

    private void syncOperationalDocuments() {
        syncPayablesFromPurchaseOrders();
        syncReceivablesFromInsuranceSales();
        syncReceivablesFromCashSales();
    }

    private void syncPayablesFromPurchaseOrders() {
        List<PurchaseOrder> purchaseOrders = purchaseOrderRepository.findAll().stream()
                .filter(po -> po.getStatus() == PurchaseOrderStatus.APPROVED || po.getStatus() == PurchaseOrderStatus.COMPLETED)
                .toList();

        for (PurchaseOrder po : purchaseOrders) {
            payableRepository.findByPurchaseOrder_PoId(po.getPoId()).orElseGet(() -> {
                FinancePayableInvoice invoice = new FinancePayableInvoice();
                invoice.setDocumentNumber("AP-" + po.getPoId());
                if (po.getSupplierId() != null) {
                    supplierRepository.findById(po.getSupplierId().longValue()).ifPresent(invoice::setSupplier);
                }
                invoice.setPurchaseOrder(po);
                invoice.setIssueDate(po.getOrderDate() != null ? po.getOrderDate() : LocalDate.now());
                invoice.setDueDate(po.getExpectedDate() != null ? po.getExpectedDate().plusDays(14) : invoice.getIssueDate().plusDays(30));
                BigDecimal amount = BigDecimal.valueOf(po.getTotalAmount() != null ? po.getTotalAmount() : 0);
                invoice.setSubtotalAmount(amount);
                invoice.setTaxAmount(BigDecimal.ZERO);
                invoice.setTotalAmount(amount);
                invoice.setPaidAmount(BigDecimal.ZERO);
                invoice.setBalanceDue(amount);
                invoice.setPriorityLevel(po.getStatus() == PurchaseOrderStatus.COMPLETED ? "HIGH" : "NORMAL");
                invoice.setStatus(invoice.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "OPEN");
                FinancePayableInvoice saved = payableRepository.save(invoice);
                ensureOperationalJournal(
                        "AP_INVOICE",
                        saved.getId(),
                        saved.getIssueDate(),
                        "Vendor bill for PO " + (po.getPoNumber() != null ? po.getPoNumber() : po.getPoId()),
                        amount,
                        "1140",
                        "2110"
                );
                return saved;
            });
        }
    }

    private void syncReceivablesFromInsuranceSales() {
        List<SaleTransaction> insuranceSales = saleTransactionRepository.findAll().stream()
                .filter(sale -> sale.getPaymentMethod() == PaymentMethod.INSURANCE)
                .toList();

        for (SaleTransaction sale : insuranceSales) {
            receivableRepository.findBySaleTransaction_Id(sale.getId()).orElseGet(() -> {
                FinanceReceivableInvoice invoice = new FinanceReceivableInvoice();
                invoice.setDocumentNumber("AR-" + sale.getId());
                invoice.setSaleTransaction(sale);
                invoice.setCustomerName("Insurance Claim #" + sale.getId());
                invoice.setIssueDate(sale.getTransactionTimestamp().toLocalDate());
                invoice.setDueDate(invoice.getIssueDate().plusDays(30));
                invoice.setTotalAmount(sale.getNetAmount());
                invoice.setCollectedAmount(BigDecimal.ZERO);
                invoice.setBalanceDue(sale.getNetAmount());
                invoice.setStatus(invoice.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "OPEN");
                FinanceReceivableInvoice saved = receivableRepository.save(invoice);
                ensureOperationalJournal(
                        "AR_INVOICE",
                        saved.getId(),
                        saved.getIssueDate(),
                        "Insurance receivable for sale #" + sale.getId(),
                        sale.getNetAmount(),
                        "1130",
                        "4110"
                );
                return saved;
            });
        }
    }

    private void syncReceivablesFromCashSales() {
        List<SaleTransaction> cashSales = saleTransactionRepository.findAll().stream()
                .filter(sale -> sale.getPaymentMethod() == PaymentMethod.CASH)
                .toList();

        for (SaleTransaction sale : cashSales) {
            receivableRepository.findBySaleTransaction_Id(sale.getId()).orElseGet(() -> {
                FinanceReceivableInvoice invoice = new FinanceReceivableInvoice();
                invoice.setDocumentNumber("AR-POS-" + sale.getId());
                invoice.setSaleTransaction(sale);
                invoice.setCustomerName("POS Retail Cash Sale #" + sale.getId());
                invoice.setIssueDate(sale.getTransactionTimestamp().toLocalDate());
                invoice.setDueDate(sale.getTransactionTimestamp().toLocalDate());
                invoice.setTotalAmount(sale.getNetAmount());
                invoice.setCollectedAmount(sale.getNetAmount());
                invoice.setBalanceDue(BigDecimal.ZERO);
                invoice.setStatus("COLLECTED");
                invoice.setPayerType("RETAIL_CASH");
                
                FinanceReceivableInvoice saved = receivableRepository.save(invoice);
                
                // 1. Post matching Journal Entry: Debit Cash/Treasury (1120), Credit Revenue (4110)
                ensureOperationalJournal(
                        "AR_CASH_INVOICE",
                        saved.getId(),
                        saved.getIssueDate(),
                        "POS Cash sale #" + sale.getId(),
                        sale.getNetAmount(),
                        "1120", // Cash/Treasury
                        "4110"  // Sales Revenue
                );

                // 2. Increment cash balance of the first active bank/treasury account
                List<FinanceBankAccount> banks = bankAccountRepository.findAll();
                if (!banks.isEmpty()) {
                    FinanceBankAccount bank = banks.get(0);
                    
                    // Create finance payment record
                    FinancePayment payment = new FinancePayment();
                    payment.setPaymentType("RECEIVABLE");
                    payment.setReceivableInvoice(saved);
                    payment.setBankAccount(bank);
                    payment.setPaymentDate(sale.getTransactionTimestamp().toLocalDate());
                    payment.setAmount(sale.getNetAmount());
                    payment.setPaymentMethod("CASH");
                    payment.setReferenceNumber("POS-CASH-" + sale.getId());
                    payment.setNotes("POS Cash Sale settled immediately");
                    paymentRepository.save(payment);

                    // Update bank balances
                    bank.setCurrentBalance(bank.getCurrentBalance().add(sale.getNetAmount()));
                    bank.setAvailableBalance(bank.getAvailableBalance().add(sale.getNetAmount()));
                    bank.setLastReconciledAt(java.time.LocalDateTime.now());
                    bankAccountRepository.save(bank);
                }

                return saved;
            });
        }
    }

    private FinancialDashboardDto buildDashboard() {
        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        BigDecimal totalBankBalance = bankAccountRepository.findAll().stream()
                .map(FinanceBankAccount::getCurrentBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<FinancePayableInvoice> payables = payableRepository.findAll();
        List<FinanceReceivableInvoice> receivables = receivableRepository.findAll();

        BigDecimal openPayables = payables.stream()
                .filter(this::isOpenPayable)
                .map(FinancePayableInvoice::getBalanceDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long overduePayables = payables.stream().filter(i -> "OVERDUE".equals(i.getStatus())).count();

        BigDecimal openReceivables = receivables.stream()
                .filter(this::isOpenReceivable)
                .map(FinanceReceivableInvoice::getBalanceDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long overdueReceivables = receivables.stream().filter(i -> "OVERDUE".equals(i.getStatus())).count();

        BigDecimal monthSales = saleTransactionRepository.findAll().stream()
                .filter(sale -> !sale.getTransactionTimestamp().toLocalDate().isBefore(startOfMonth))
                .map(SaleTransaction::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal monthPurchases = payables.stream()
                .filter(invoice -> !invoice.getIssueDate().isBefore(startOfMonth))
                .map(FinancePayableInvoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal incoming = paymentRepository.findAll().stream()
                .filter(payment -> "RECEIVABLE".equals(payment.getPaymentType()) && !payment.getPaymentDate().isBefore(startOfMonth))
                .map(FinancePayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outgoing = paymentRepository.findAll().stream()
                .filter(payment -> "PAYABLE".equals(payment.getPaymentType()) && !payment.getPaymentDate().isBefore(startOfMonth))
                .map(FinancePayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new FinancialDashboardDto(
                totalBankBalance,
                openPayables,
                overduePayables,
                openReceivables,
                overdueReceivables,
                monthSales,
                monthPurchases,
                incoming.subtract(outgoing),
                bankAccountRepository.count(),
                journalEntryRepository.count()
        );
    }

    private boolean isOpenPayable(FinancePayableInvoice invoice) {
        return "OPEN".equals(invoice.getStatus()) || "PARTIALLY_PAID".equals(invoice.getStatus()) || "OVERDUE".equals(invoice.getStatus());
    }

    private boolean isOpenReceivable(FinanceReceivableInvoice invoice) {
        return "OPEN".equals(invoice.getStatus()) || "PARTIALLY_COLLECTED".equals(invoice.getStatus()) || "OVERDUE".equals(invoice.getStatus());
    }

    private void applyOutgoingPayment(FinancePayableInvoice invoice, FinanceBankAccount bank, CreatePaymentRequest request) {
        if (request.amount().compareTo(invoice.getBalanceDue()) > 0) {
            throw new IllegalArgumentException("Payment exceeds payable balance");
        }
        FinancePayment payment = new FinancePayment();
        payment.setPaymentType("PAYABLE");
        payment.setPayableInvoice(invoice);
        payment.setBankAccount(bank);
        payment.setPaymentDate(request.paymentDate());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setReferenceNumber(request.referenceNumber());
        payment.setNotes(request.notes());
        paymentRepository.save(payment);

        invoice.setPaidAmount(invoice.getPaidAmount().add(request.amount()));
        invoice.setBalanceDue(invoice.getTotalAmount().subtract(invoice.getPaidAmount()));
        invoice.setStatus(invoice.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0 ? "PAID" : "PARTIALLY_PAID");
        payableRepository.save(invoice);

        bank.setCurrentBalance(bank.getCurrentBalance().subtract(request.amount()));
        bank.setAvailableBalance(bank.getAvailableBalance().subtract(request.amount()));
        bank.setLastReconciledAt(java.time.LocalDateTime.now());
        bankAccountRepository.save(bank);
    }

    private void applyIncomingPayment(FinanceReceivableInvoice invoice, FinanceBankAccount bank, CreatePaymentRequest request) {
        if (request.amount().compareTo(invoice.getBalanceDue()) > 0) {
            throw new IllegalArgumentException("Collection exceeds receivable balance");
        }
        FinancePayment payment = new FinancePayment();
        payment.setPaymentType("RECEIVABLE");
        payment.setReceivableInvoice(invoice);
        payment.setBankAccount(bank);
        payment.setPaymentDate(request.paymentDate());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setReferenceNumber(request.referenceNumber());
        payment.setNotes(request.notes());
        paymentRepository.save(payment);

        invoice.setCollectedAmount(invoice.getCollectedAmount().add(request.amount()));
        invoice.setBalanceDue(invoice.getTotalAmount().subtract(invoice.getCollectedAmount()));
        invoice.setStatus(invoice.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0 ? "COLLECTED" : "PARTIALLY_COLLECTED");
        receivableRepository.save(invoice);

        bank.setCurrentBalance(bank.getCurrentBalance().add(request.amount()));
        bank.setAvailableBalance(bank.getAvailableBalance().add(request.amount()));
        bank.setLastReconciledAt(java.time.LocalDateTime.now());
        bankAccountRepository.save(bank);
    }

    private void ensureOperationalJournal(String referenceType, Long referenceId, LocalDate date, String description, BigDecimal amount, String debitCode, String creditCode) {
        if (journalEntryRepository.findByReferenceTypeAndReferenceId(referenceType, referenceId).isPresent()) {
            return;
        }
        createJournal(referenceType, referenceId, date, description, amount, debitCode, creditCode);
    }

    private void ensurePaymentJournal(String referenceType, Long referenceId, LocalDate date, String description, BigDecimal amount, String debitCode, String creditCode) {
        createJournal(referenceType + "-" + System.nanoTime(), referenceId, date, description, amount, debitCode, creditCode);
    }

    private void createJournal(String referenceType, Long referenceId, LocalDate date, String description, BigDecimal amount, String debitCode, String creditCode) {
        JournalEntry entry = new JournalEntry();
        entry.setEntryNumber("JE-" + referenceType + "-" + referenceId + "-" + System.currentTimeMillis());
        entry.setEntryDate(date);
        entry.setReferenceType(referenceType);
        entry.setReferenceId(referenceId);
        entry.setDescription(description);

        JournalEntryLine debitLine = new JournalEntryLine();
        debitLine.setJournalEntry(entry);
        debitLine.setGlAccount(findAccount(debitCode));
        debitLine.setLineDescription(description);
        debitLine.setDebitAmount(amount);
        debitLine.setCreditAmount(BigDecimal.ZERO);

        JournalEntryLine creditLine = new JournalEntryLine();
        creditLine.setJournalEntry(entry);
        creditLine.setGlAccount(findAccount(creditCode));
        creditLine.setLineDescription(description);
        creditLine.setDebitAmount(BigDecimal.ZERO);
        creditLine.setCreditAmount(amount);

        entry.getLines().add(debitLine);
        entry.getLines().add(creditLine);
        journalEntryRepository.save(entry);
    }

    private GlAccount findAccount(String code) {
        return glAccountRepository.findByAccountCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("GL account not found: " + code));
    }

    private FinanceBankAccountDto toBankDto(FinanceBankAccount bank) {
        return new FinanceBankAccountDto(
                bank.getId(),
                bank.getBankName(),
                bank.getAccountName(),
                bank.getAccountNumber(),
                bank.getIban(),
                bank.getCurrencyCode(),
                bank.getCurrentBalance(),
                bank.getAvailableBalance(),
                bank.getStatus(),
                bank.getLastReconciledAt()
        );
    }

    private FinanceInvoiceDto toPayableDto(FinancePayableInvoice invoice) {
        String supplierName = invoice.getSupplier() != null ? invoice.getSupplier().getSupplierName() : "Supplier #" + invoice.getId();
        String sourceReference = invoice.getPurchaseOrder() != null
                ? (invoice.getPurchaseOrder().getPoNumber() != null ? invoice.getPurchaseOrder().getPoNumber() : "PO-" + invoice.getPurchaseOrder().getPoId())
                : "Manual";
        return new FinanceInvoiceDto(
                invoice.getId(),
                invoice.getDocumentNumber(),
                supplierName,
                sourceReference,
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getStatus(),
                invoice.getTotalAmount(),
                invoice.getPaidAmount(),
                invoice.getBalanceDue(),
                invoice.getPriorityLevel()
        );
    }

    private FinanceInvoiceDto toReceivableDto(FinanceReceivableInvoice invoice) {
        String sourceReference = invoice.getSaleTransaction() != null ? "Sale #" + invoice.getSaleTransaction().getId() : "Manual";
        return new FinanceInvoiceDto(
                invoice.getId(),
                invoice.getDocumentNumber(),
                invoice.getCustomerName(),
                sourceReference,
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getStatus(),
                invoice.getTotalAmount(),
                invoice.getCollectedAmount(),
                invoice.getBalanceDue(),
                invoice.getPayerType()
        );
    }

    private JournalEntryDto toJournalEntryDto(JournalEntry entry) {
        return new JournalEntryDto(
                entry.getId(),
                entry.getEntryNumber(),
                entry.getEntryDate(),
                entry.getReferenceType(),
                entry.getReferenceId(),
                entry.getDescription(),
                entry.getStatus(),
                entry.getLines().stream()
                        .map(line -> new JournalEntryLineDto(
                                line.getGlAccount().getAccountCode(),
                                line.getGlAccount().getAccountName(),
                                line.getDebitAmount(),
                                line.getCreditAmount(),
                                line.getLineDescription()
                        ))
                        .toList()
        );
    }
}
