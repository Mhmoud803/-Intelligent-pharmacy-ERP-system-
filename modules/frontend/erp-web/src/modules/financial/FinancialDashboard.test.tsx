import { describe, it, expect, vi, beforeEach } from 'vitest';
import userEvent from '@testing-library/user-event';
import FinancialDashboard from './FinancialDashboard';
import { financialApi, type FinancialWorkspace } from './financialApi';
import { renderWithProviders, screen, waitFor } from '../../test/utils';

const mockWorkspace: FinancialWorkspace = {
  dashboard: {
    totalBankBalance: 150000.5,
    openPayables: 45000.25,
    overduePayablesCount: 2,
    openReceivables: 65000,
    overdueReceivablesCount: 1,
    monthSales: 120000,
    monthPurchases: 75000,
    monthNetFlow: 45000.5,
    bankAccountsCount: 2,
    journalEntriesCount: 14,
  },
  banks: [
    {
      id: 1,
      bankName: 'CIB Bank',
      accountName: 'Main Corporate Account',
      accountNumber: '123456789',
      iban: 'EG12345678901234567890123',
      currencyCode: 'EGP',
      currentBalance: 100000.5,
      availableBalance: 100000.5,
      status: 'ACTIVE',
      lastReconciledAt: null,
    },
  ],
  payables: [],
  receivables: [],
  accounts: [],
  journalEntries: [],
};

describe('<FinancialDashboard /> Translation and i18n', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('renders dynamic Arabic UI and sets layout container to RTL by default', async () => {
    const spy = vi.spyOn(financialApi, 'getWorkspace').mockResolvedValue(mockWorkspace);
    
    const { container } = renderWithProviders(<FinancialDashboard />);

    await waitFor(() => {
      expect(spy).toHaveBeenCalledTimes(1);
    });

    // Verify Arabic titles
    expect(screen.getByText('مركز التحكم المالي')).toBeInTheDocument();
    expect(screen.getByText('السيولة البنكية')).toBeInTheDocument();
    expect(screen.getByText('الحسابات الدائنة (الموردين)')).toBeInTheDocument();
    expect(screen.getByText('الحسابات المدينة (العملاء)')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'نظرة عامة' })).toBeInTheDocument();

    // Verify Arabic currency formatting (e.g., uses Arabic numerals and Egyptian Pound ج.م. symbol)
    expect(screen.getByText(/١٥٠٬٠٠٠٫٥٠/)).toBeInTheDocument(); // 150000.5 in Arabic format

    // Verify root is RTL
    const rtlContainer = container.querySelector('[dir="rtl"]');
    expect(rtlContainer).not.toBeNull();
  });

  it('toggles seamlessly to English LTR when the language switcher is clicked', async () => {
    vi.spyOn(financialApi, 'getWorkspace').mockResolvedValue(mockWorkspace);
    const user = userEvent.setup();
    const { container } = renderWithProviders(<FinancialDashboard />);

    // Wait for the workspace loading to complete
    await screen.findByText('مركز التحكم المالي');

    // Click the toggle button to switch to English
    const toggleBtn = screen.getByRole('button', { name: /English/ });
    await user.click(toggleBtn);

    // Verify English translation
    expect(screen.getByText('Finance Command Center')).toBeInTheDocument();
    expect(screen.getByText('Bank liquidity')).toBeInTheDocument();
    expect(screen.getByText('Accounts payable')).toBeInTheDocument();
    expect(screen.getByText('Accounts receivable')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Overview' })).toBeInTheDocument();

    // Verify English currency formatting (e.g., EGP 150,000.50)
    expect(screen.getByText(/EGP\s*150,000.50/)).toBeInTheDocument();

    // Verify root direction changes to LTR
    const ltrContainer = container.querySelector('[dir="ltr"]');
    expect(ltrContainer).not.toBeNull();
  });
});
