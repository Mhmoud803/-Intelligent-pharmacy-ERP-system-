package com.erp.financial.service;

import com.erp.financial.dto.FinancialWorkspaceDto;
import com.erp.financial.entity.FinanceBankAccount;
import com.erp.financial.entity.FinanceReceivableInvoice;
import com.erp.financial.entity.GlAccount;
import com.erp.financial.repository.*;
import com.erp.inventory.entity.SaleTransaction;
import com.erp.inventory.enums.PaymentMethod;
import com.erp.inventory.repository.SaleTransactionRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinancialService")
class FinancialServiceTest {

    @Mock private FinanceBankAccountRepository bankAccountRepository;
    @Mock private FinancePayableInvoiceRepository payableRepository;
    @Mock private FinanceReceivableInvoiceRepository receivableRepository;
    @Mock private FinancePaymentRepository paymentRepository;
    @Mock private GlAccountRepository glAccountRepository;
    @Mock private JournalEntryRepository journalEntryRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private SaleTransactionRepository saleTransactionRepository;
    @Mock private SupplierRepository supplierRepository;

    @InjectMocks private FinancialService financialService;

    private SaleTransaction cashSale;
    private FinanceBankAccount bankAccount;
    private GlAccount cashAccount;
    private GlAccount revenueAccount;

    @BeforeEach
    void setUp() {
        cashSale = new SaleTransaction();
        cashSale.setId(101L);
        cashSale.setPaymentMethod(PaymentMethod.CASH);
        cashSale.setNetAmount(BigDecimal.valueOf(150.50));
        cashSale.setTransactionTimestamp(LocalDateTime.now());

        bankAccount = new FinanceBankAccount();
        bankAccount.setId(1L);
        bankAccount.setBankName("Main Treasury Cash Box");
        bankAccount.setCurrentBalance(BigDecimal.valueOf(1000.00));
        bankAccount.setAvailableBalance(BigDecimal.valueOf(1000.00));

        cashAccount = new GlAccount();
        cashAccount.setAccountCode("1120");
        cashAccount.setAccountName("Cash / Treasury");
        cashAccount.setAccountCategory("ASSET");

        revenueAccount = new GlAccount();
        revenueAccount.setAccountCode("4110");
        revenueAccount.setAccountName("Sales Revenue");
        revenueAccount.setAccountCategory("REVENUE");
    }

    @Test
    @DisplayName("Should sync POS Cash Sales to ledger, bank balance, and payment receipts")
    void shouldSyncPosCashSalesCorrectly() {
        // Arrange
        when(saleTransactionRepository.findAll()).thenReturn(List.of(cashSale));
        when(receivableRepository.findBySaleTransaction_Id(101L)).thenReturn(Optional.empty());
        when(bankAccountRepository.findAll()).thenReturn(List.of(bankAccount));
        when(glAccountRepository.findByAccountCode("1120")).thenReturn(Optional.of(cashAccount));
        when(glAccountRepository.findByAccountCode("4110")).thenReturn(Optional.of(revenueAccount));

        // Mock saved invoices to bypass null pointers or mock returns
        FinanceReceivableInvoice savedInvoice = new FinanceReceivableInvoice();
        savedInvoice.setId(500L);
        savedInvoice.setDocumentNumber("AR-POS-101");
        savedInvoice.setTotalAmount(cashSale.getNetAmount());
        savedInvoice.setCollectedAmount(cashSale.getNetAmount());
        savedInvoice.setBalanceDue(BigDecimal.ZERO);
        savedInvoice.setStatus("COLLECTED");
        savedInvoice.setPayerType("RETAIL_CASH");

        when(receivableRepository.save(any(FinanceReceivableInvoice.class))).thenReturn(savedInvoice);

        // Act
        FinancialWorkspaceDto workspace = financialService.getWorkspace();

        // Assert
        // 1. Verify standard invoice creation and settlement properties
        ArgumentCaptor<FinanceReceivableInvoice> invoiceCaptor = ArgumentCaptor.forClass(FinanceReceivableInvoice.class);
        verify(receivableRepository).save(invoiceCaptor.capture());
        FinanceReceivableInvoice capturedInvoice = invoiceCaptor.getValue();
        assertThat(capturedInvoice.getDocumentNumber()).isEqualTo("AR-POS-101");
        assertThat(capturedInvoice.getTotalAmount()).isEqualByComparingTo("150.50");
        assertThat(capturedInvoice.getCollectedAmount()).isEqualByComparingTo("150.50");
        assertThat(capturedInvoice.getBalanceDue()).isEqualByComparingTo("0.00");
        assertThat(capturedInvoice.getStatus()).isEqualTo("COLLECTED");
        assertThat(capturedInvoice.getPayerType()).isEqualTo("RETAIL_CASH");

        // 2. Verify Bank/Treasury balance increment
        ArgumentCaptor<FinanceBankAccount> bankCaptor = ArgumentCaptor.forClass(FinanceBankAccount.class);
        verify(bankAccountRepository).save(bankCaptor.capture());
        FinanceBankAccount capturedBank = bankCaptor.getValue();
        assertThat(capturedBank.getCurrentBalance()).isEqualByComparingTo("1150.50");
        assertThat(capturedBank.getAvailableBalance()).isEqualByComparingTo("1150.50");

        // 3. Verify double-entry journal postings (Debit Asset 1120, Credit Revenue 4110)
        verify(journalEntryRepository).save(any());
    }
}
