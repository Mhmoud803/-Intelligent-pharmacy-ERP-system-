import apiClient from '../inventory/lib/api/client';

// ── Core workspace types ────────────────────────────────────────────────────

export interface FinancialDashboard {
  totalBankBalance: number;
  openPayables: number;
  overduePayablesCount: number;
  openReceivables: number;
  overdueReceivablesCount: number;
  monthSales: number;
  monthPurchases: number;
  monthNetFlow: number;
  bankAccountsCount: number;
  journalEntriesCount: number;
}

export interface BankAccount {
  id: number;
  bankName: string;
  accountName: string;
  accountNumber: string;
  iban: string | null;
  currencyCode: string;
  currentBalance: number;
  availableBalance: number;
  status: string;
  lastReconciledAt: string | null;
}

export interface FinanceInvoice {
  id: number;
  documentNumber: string;
  counterpartyName: string;
  sourceReference: string;
  issueDate: string;
  dueDate: string;
  status: string;
  totalAmount: number;
  settledAmount: number;
  balanceDue: number;
  priorityOrPayer: string;
}

export interface LedgerAccount {
  id: number;
  accountCode: string;
  accountName: string;
  accountCategory: string;
  allowPosting: boolean;
  active: boolean;
}

export interface JournalEntryLine {
  accountCode: string;
  accountName: string;
  debitAmount: number;
  creditAmount: number;
  lineDescription: string;
}

export interface JournalEntry {
  id: number;
  entryNumber: string;
  entryDate: string;
  referenceType: string | null;
  referenceId: number | null;
  description: string | null;
  status: string;
  lines: JournalEntryLine[];
}

export interface FinancialWorkspace {
  dashboard: FinancialDashboard;
  banks: BankAccount[];
  payables: FinanceInvoice[];
  receivables: FinanceInvoice[];
  accounts: LedgerAccount[];
  journalEntries: JournalEntry[];
}

// ── Payment payloads ────────────────────────────────────────────────────────

export interface CreateBankAccountPayload {
  bankName: string;
  accountName: string;
  accountNumber: string;
  iban?: string;
  currencyCode?: string;
  openingBalance: number;
}

export interface CreatePaymentPayload {
  amount: number;
  bankAccountId: number;
  paymentDate: string;
  paymentMethod: string;
  referenceNumber?: string;
  notes?: string;
}

// ── Period KPI types ────────────────────────────────────────────────────────

export interface SaleInvoiceLine {
  productName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface SaleInvoiceSummary {
  id: number;
  documentNumber: string;
  date: string;
  paymentMethod: string;
  itemCount: number;
  totalAmount: number;
  netAmount: number;
  lines: SaleInvoiceLine[];
}

export type Period = 'day' | 'week' | 'month';

export interface PeriodKpi {
  period: string;
  totalSales: number;
  totalCogs: number;
  totalPurchases: number;
  netIncome: number;
  invoices: SaleInvoiceSummary[];
}

// ── API client ──────────────────────────────────────────────────────────────

export const financialApi = {
  getWorkspace: async (): Promise<FinancialWorkspace> => {
    const { data } = await apiClient.get<FinancialWorkspace>('/financial/workspace');
    return data;
  },

  getPeriodKpi: async (period: Period): Promise<PeriodKpi> => {
    const { data } = await apiClient.get<PeriodKpi>(`/financial/kpi?period=${period}`);
    return data;
  },

  createBankAccount: async (payload: CreateBankAccountPayload): Promise<BankAccount> => {
    const { data } = await apiClient.post<BankAccount>('/financial/banks', payload);
    return data;
  },

  registerPayablePayment: async (invoiceId: number, payload: CreatePaymentPayload): Promise<FinanceInvoice> => {
    const { data } = await apiClient.post<FinanceInvoice>(`/financial/payables/${invoiceId}/payments`, payload);
    return data;
  },

  registerReceivablePayment: async (invoiceId: number, payload: CreatePaymentPayload): Promise<FinanceInvoice> => {
    const { data } = await apiClient.post<FinanceInvoice>(`/financial/receivables/${invoiceId}/payments`, payload);
    return data;
  },
};
