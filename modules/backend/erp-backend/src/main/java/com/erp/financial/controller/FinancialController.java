package com.erp.financial.controller;

import com.erp.financial.dto.*;
import com.erp.financial.service.FinancialService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/financial")
@CrossOrigin(origins = "*")
public class FinancialController {

    private final FinancialService financialService;

    public FinancialController(FinancialService financialService) {
        this.financialService = financialService;
    }

    @GetMapping("/workspace")
    public FinancialWorkspaceDto getWorkspace() {
        return financialService.getWorkspace();
    }

    @GetMapping("/dashboard")
    public FinancialDashboardDto getDashboard() {
        return financialService.getDashboard();
    }

    @GetMapping("/kpi")
    public com.erp.financial.dto.PeriodKpiDto getKpi(
            @RequestParam(name = "period", defaultValue = "month") String period) {
        return financialService.getPeriodKpi(period);
    }

    @GetMapping("/banks")
    public List<FinanceBankAccountDto> getBanks() {
        return financialService.listBanks();
    }

    @PostMapping("/banks")
    public ResponseEntity<FinanceBankAccountDto> createBank(@Valid @RequestBody CreateBankAccountRequest request) {
        return ResponseEntity.ok(financialService.createBankAccount(request));
    }

    @GetMapping("/payables")
    public List<FinanceInvoiceDto> getPayables() {
        return financialService.listPayables();
    }

    @PostMapping("/payables/{invoiceId}/payments")
    public ResponseEntity<FinanceInvoiceDto> payPayable(
            @PathVariable Long invoiceId,
            @Valid @RequestBody CreatePaymentRequest request
    ) {
        return ResponseEntity.ok(financialService.registerPayablePayment(invoiceId, request));
    }

    @GetMapping("/receivables")
    public List<FinanceInvoiceDto> getReceivables() {
        return financialService.listReceivables();
    }

    @PostMapping("/receivables/{invoiceId}/payments")
    public ResponseEntity<FinanceInvoiceDto> collectReceivable(
            @PathVariable Long invoiceId,
            @Valid @RequestBody CreatePaymentRequest request
    ) {
        return ResponseEntity.ok(financialService.registerReceivablePayment(invoiceId, request));
    }

    @GetMapping("/ledger/accounts")
    public List<GlAccountDto> getAccounts() {
        return financialService.listAccounts();
    }

    @GetMapping("/ledger/entries")
    public List<JournalEntryDto> getEntries() {
        return financialService.listJournalEntries();
    }
}
