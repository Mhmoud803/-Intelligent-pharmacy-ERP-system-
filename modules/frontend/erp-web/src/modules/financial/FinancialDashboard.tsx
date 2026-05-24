import React, { useEffect, useMemo, useState } from 'react';
import { AlertCircle, ArrowDownLeft, ArrowUpRight, Building2, Landmark, Loader2, Receipt, RefreshCw, Wallet } from 'lucide-react';
import { toast } from 'sonner';
import { financialApi, type BankAccount, type FinanceInvoice, type FinancialWorkspace, type JournalEntry } from './financialApi';

type TabKey = 'overview' | 'banks' | 'payables' | 'receivables' | 'ledger';

const currencyFormatter = new Intl.NumberFormat('en-EG', {
  style: 'currency',
  currency: 'EGP',
  minimumFractionDigits: 2,
});

const today = new Date().toISOString().slice(0, 10);

function formatCurrency(value: number) {
  return currencyFormatter.format(value ?? 0);
}

function statusTone(status: string) {
  if (status.includes('OVERDUE')) return 'bg-rose-50 text-rose-700 border-rose-100';
  if (status.includes('PAID') || status.includes('COLLECTED')) return 'bg-emerald-50 text-emerald-700 border-emerald-100';
  return 'bg-amber-50 text-amber-700 border-amber-100';
}

function KpiCard({
  title,
  value,
  subtitle,
  icon,
  accent,
}: {
  title: string;
  value: string;
  subtitle: string;
  icon: React.ReactNode;
  accent: string;
}) {
  return (
    <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm">
      <div className="mb-4 flex items-start justify-between">
        <div>
          <p className="text-sm uppercase tracking-[0.2em] text-slate-500">{title}</p>
          <p className="mt-3 text-3xl font-bold text-slate-950">{value}</p>
        </div>
        <div className={`rounded-2xl p-3 text-white shadow-sm ${accent}`}>{icon}</div>
      </div>
      <p className="text-sm text-slate-500">{subtitle}</p>
    </div>
  );
}

function SectionCard({ title, description, action, children }: { title: string; description: string; action?: React.ReactNode; children: React.ReactNode }) {
  return (
    <section className="rounded-3xl border border-slate-200 bg-white shadow-sm">
      <div className="flex flex-col gap-3 border-b border-slate-100 px-6 py-5 md:flex-row md:items-center md:justify-between">
        <div>
          <h2 className="text-xl font-semibold text-slate-950">{title}</h2>
          <p className="mt-1 text-sm text-slate-500">{description}</p>
        </div>
        {action}
      </div>
      <div className="p-6">{children}</div>
    </section>
  );
}

function InvoicePaymentForm({
  invoice,
  banks,
  kind,
  onSubmit,
}: {
  invoice: FinanceInvoice;
  banks: BankAccount[];
  kind: 'payable' | 'receivable';
  onSubmit: (invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) => Promise<void>;
}) {
  const [amount, setAmount] = useState(String(invoice.balanceDue));
  const [bankAccountId, setBankAccountId] = useState(String(banks[0]?.id ?? ''));
  const [paymentDate, setPaymentDate] = useState(today);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!bankAccountId) {
      toast.error('Select a bank account first.');
      return;
    }
    setSubmitting(true);
    try {
      await onSubmit(invoice.id, {
        amount: Number(amount),
        bankAccountId: Number(bankAccountId),
        paymentDate,
        paymentMethod: kind === 'payable' ? 'BANK_TRANSFER' : 'DEPOSIT',
        referenceNumber: `${kind.toUpperCase()}-${invoice.documentNumber}`,
      });
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="grid gap-3 rounded-2xl border border-slate-200 bg-slate-50 p-4 md:grid-cols-4">
      <input type="number" min="0.01" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm" placeholder="Amount" />
      <select value={bankAccountId} onChange={(e) => setBankAccountId(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm">
        {banks.map((bank) => (
          <option key={bank.id} value={bank.id}>
            {bank.bankName} - {bank.accountName}
          </option>
        ))}
      </select>
      <input type="date" value={paymentDate} onChange={(e) => setPaymentDate(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm" />
      <button type="submit" disabled={submitting} className="rounded-xl bg-slate-950 px-4 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
        {submitting ? 'Posting...' : kind === 'payable' ? 'Post Payment' : 'Post Collection'}
      </button>
    </form>
  );
}

export default function FinancialDashboard() {
  const [workspace, setWorkspace] = useState<FinancialWorkspace | null>(null);
  const [activeTab, setActiveTab] = useState<TabKey>('overview');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [submittingBank, setSubmittingBank] = useState(false);
  const [expandedPayableId, setExpandedPayableId] = useState<number | null>(null);
  const [expandedReceivableId, setExpandedReceivableId] = useState<number | null>(null);
  const [bankForm, setBankForm] = useState({
    bankName: '',
    accountName: '',
    accountNumber: '',
    iban: '',
    openingBalance: '0',
  });

  async function loadWorkspace(showRefreshing = false) {
    if (showRefreshing) setRefreshing(true);
    else setLoading(true);
    try {
      const data = await financialApi.getWorkspace();
      setWorkspace(data);
    } catch (error: any) {
      toast.error(error?.message ?? 'Unable to load the financial workspace.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => {
    loadWorkspace();
  }, []);

  const overdueSummary = useMemo(() => {
    if (!workspace) return 'No data yet';
    return `${workspace.dashboard.overduePayablesCount} AP overdue / ${workspace.dashboard.overdueReceivablesCount} AR overdue`;
  }, [workspace]);

  async function handleCreateBank(e: React.FormEvent) {
    e.preventDefault();
    setSubmittingBank(true);
    try {
      await financialApi.createBankAccount({
        bankName: bankForm.bankName,
        accountName: bankForm.accountName,
        accountNumber: bankForm.accountNumber,
        iban: bankForm.iban || undefined,
        openingBalance: Number(bankForm.openingBalance),
      });
      toast.success('Bank account created.');
      setBankForm({ bankName: '', accountName: '', accountNumber: '', iban: '', openingBalance: '0' });
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? 'Unable to create bank account.');
    } finally {
      setSubmittingBank(false);
    }
  }

  async function handlePayablePayment(invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) {
    try {
      await financialApi.registerPayablePayment(invoiceId, payload);
      toast.success('Payable payment posted.');
      setExpandedPayableId(null);
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? 'Unable to post payable payment.');
    }
  }

  async function handleReceivableCollection(invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) {
    try {
      await financialApi.registerReceivablePayment(invoiceId, payload);
      toast.success('Receivable collection posted.');
      setExpandedReceivableId(null);
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? 'Unable to post receivable collection.');
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f7fb]">
        <div className="flex items-center gap-3 rounded-2xl border border-slate-200 bg-white px-6 py-4 text-slate-700 shadow-sm">
          <Loader2 className="h-5 w-5 animate-spin" />
          Loading finance workspace...
        </div>
      </div>
    );
  }

  if (!workspace) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f7fb] p-6">
        <div className="max-w-md rounded-3xl border border-rose-200 bg-white p-8 text-center shadow-sm">
          <AlertCircle className="mx-auto mb-4 h-10 w-10 text-rose-500" />
          <h1 className="text-xl font-semibold text-slate-950">Financial workspace unavailable</h1>
          <p className="mt-2 text-sm text-slate-500">The module did not return data. Try refreshing after the backend starts.</p>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top,_#fef3c7,_transparent_28%),linear-gradient(180deg,_#f8fafc_0%,_#eef2ff_100%)] px-4 py-6 text-slate-900 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl space-y-6">
        <header className="rounded-[2rem] border border-slate-200 bg-white/90 p-8 shadow-sm backdrop-blur">
          <div className="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
            <div>
              <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-amber-200 bg-amber-50 px-3 py-1 text-xs font-semibold uppercase tracking-[0.22em] text-amber-700">
                Finance Command Center
              </div>
              <h1 className="text-4xl font-black tracking-tight text-slate-950">Banks, AP, AR, and ledger in one workspace</h1>
              <p className="mt-3 max-w-3xl text-base leading-7 text-slate-600">
                This module now syncs purchase orders into payables, insurance-style POS sales into receivables, and posts journal entries for invoice creation and cash movements.
              </p>
            </div>
            <button type="button" onClick={() => loadWorkspace(true)} disabled={refreshing} className="inline-flex items-center gap-2 self-start rounded-2xl bg-slate-950 px-5 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
              <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} />
              Refresh workspace
            </button>
          </div>
        </header>

        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          <KpiCard title="Bank liquidity" value={formatCurrency(workspace.dashboard.totalBankBalance)} subtitle={`${workspace.dashboard.bankAccountsCount} accounts tracked`} icon={<Building2 className="h-5 w-5" />} accent="bg-gradient-to-br from-cyan-500 to-blue-600" />
          <KpiCard title="Accounts payable" value={formatCurrency(workspace.dashboard.openPayables)} subtitle={`${workspace.payables.length} supplier invoices`} icon={<ArrowDownLeft className="h-5 w-5" />} accent="bg-gradient-to-br from-rose-500 to-orange-500" />
          <KpiCard title="Accounts receivable" value={formatCurrency(workspace.dashboard.openReceivables)} subtitle={`${workspace.receivables.length} receivable invoices`} icon={<ArrowUpRight className="h-5 w-5" />} accent="bg-gradient-to-br from-emerald-500 to-teal-600" />
          <KpiCard title="General ledger" value={String(workspace.dashboard.journalEntriesCount)} subtitle={overdueSummary} icon={<Landmark className="h-5 w-5" />} accent="bg-gradient-to-br from-amber-500 to-yellow-600" />
        </div>

        <div className="flex flex-wrap gap-3">
          {([
            ['overview', 'Overview'],
            ['banks', 'Banks'],
            ['payables', 'Payables'],
            ['receivables', 'Receivables'],
            ['ledger', 'General Ledger'],
          ] as [TabKey, string][]).map(([key, label]) => (
            <button key={key} type="button" onClick={() => setActiveTab(key)} className={`rounded-full px-5 py-2.5 text-sm font-medium transition ${activeTab === key ? 'bg-slate-950 text-white shadow-sm' : 'bg-white text-slate-600 shadow-sm hover:text-slate-950'}`}>
              {label}
            </button>
          ))}
        </div>

        {activeTab === 'overview' && (
          <div className="grid gap-6 xl:grid-cols-[1.4fr_1fr]">
            <SectionCard title="Performance snapshot" description="Live balances from the new accounting tables and operational sync points.">
              <div className="grid gap-4 md:grid-cols-2">
                <div className="rounded-2xl bg-slate-50 p-5">
                  <p className="text-sm text-slate-500">This month sales</p>
                  <p className="mt-2 text-2xl font-bold text-slate-950">{formatCurrency(workspace.dashboard.monthSales)}</p>
                </div>
                <div className="rounded-2xl bg-slate-50 p-5">
                  <p className="text-sm text-slate-500">This month purchases</p>
                  <p className="mt-2 text-2xl font-bold text-slate-950">{formatCurrency(workspace.dashboard.monthPurchases)}</p>
                </div>
                <div className="rounded-2xl bg-slate-50 p-5">
                  <p className="text-sm text-slate-500">Net cash movement</p>
                  <p className={`mt-2 text-2xl font-bold ${workspace.dashboard.monthNetFlow >= 0 ? 'text-emerald-700' : 'text-rose-700'}`}>{formatCurrency(workspace.dashboard.monthNetFlow)}</p>
                </div>
                <div className="rounded-2xl bg-slate-50 p-5">
                  <p className="text-sm text-slate-500">Overdue exposure</p>
                  <p className="mt-2 text-2xl font-bold text-slate-950">{workspace.dashboard.overduePayablesCount + workspace.dashboard.overdueReceivablesCount}</p>
                </div>
              </div>
            </SectionCard>

            <SectionCard title="Sync coverage" description="What is now flowing automatically into finance.">
              <div className="space-y-3 text-sm text-slate-600">
                <div className="rounded-2xl border border-slate-200 p-4">Approved and completed purchase orders create AP documents and inventory-to-AP journal entries.</div>
                <div className="rounded-2xl border border-slate-200 p-4">Insurance-based POS sales create AR documents and receivable-to-revenue journal entries.</div>
                <div className="rounded-2xl border border-slate-200 p-4">Bank payments and collections update invoice balances and generate matching cash journals.</div>
              </div>
            </SectionCard>
          </div>
        )}

        {activeTab === 'banks' && (
          <div className="grid gap-6 xl:grid-cols-[1.15fr_0.85fr]">
            <SectionCard title="Bank accounts" description="Treasury balances used by AP and AR settlements.">
              <div className="space-y-4">
                {workspace.banks.map((bank) => (
                  <div key={bank.id} className="rounded-2xl border border-slate-200 p-5">
                    <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
                      <div>
                        <p className="text-lg font-semibold text-slate-950">{bank.bankName}</p>
                        <p className="text-sm text-slate-500">{bank.accountName} • {bank.accountNumber}</p>
                      </div>
                      <div className="text-right">
                        <p className="text-2xl font-bold text-slate-950">{formatCurrency(bank.currentBalance)}</p>
                        <p className="text-sm text-slate-500">Available {formatCurrency(bank.availableBalance)}</p>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </SectionCard>

            <SectionCard title="Add bank account" description="Create treasury accounts that accountants can use for collections and disbursements.">
              <form onSubmit={handleCreateBank} className="space-y-4">
                <input value={bankForm.bankName} onChange={(e) => setBankForm((s) => ({ ...s, bankName: e.target.value }))} placeholder="Bank name" className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.accountName} onChange={(e) => setBankForm((s) => ({ ...s, accountName: e.target.value }))} placeholder="Account name" className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.accountNumber} onChange={(e) => setBankForm((s) => ({ ...s, accountNumber: e.target.value }))} placeholder="Account number" className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.iban} onChange={(e) => setBankForm((s) => ({ ...s, iban: e.target.value }))} placeholder="IBAN (optional)" className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.openingBalance} onChange={(e) => setBankForm((s) => ({ ...s, openingBalance: e.target.value }))} type="number" step="0.01" placeholder="Opening balance" className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <button type="submit" disabled={submittingBank} className="w-full rounded-2xl bg-slate-950 px-4 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
                  {submittingBank ? 'Creating...' : 'Create account'}
                </button>
              </form>
            </SectionCard>
          </div>
        )}

        {activeTab === 'payables' && (
          <SectionCard title="Accounts payable" description="Supplier liabilities synced from purchase orders.">
            <div className="space-y-4">
              {workspace.payables.map((invoice) => (
                <div key={invoice.id} className="rounded-2xl border border-slate-200 p-5">
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-lg font-semibold text-slate-950">{invoice.documentNumber}</p>
                        <span className={`rounded-full border px-2.5 py-1 text-xs font-medium ${statusTone(invoice.status)}`}>{invoice.status}</span>
                      </div>
                      <p className="mt-2 text-sm text-slate-600">{invoice.counterpartyName}</p>
                      <p className="text-sm text-slate-500">Source: {invoice.sourceReference} • Due {invoice.dueDate}</p>
                    </div>
                    <div className="text-right">
                      <p className="text-xl font-bold text-slate-950">{formatCurrency(invoice.balanceDue)}</p>
                      <p className="text-sm text-slate-500">Paid {formatCurrency(invoice.settledAmount)} of {formatCurrency(invoice.totalAmount)}</p>
                    </div>
                  </div>
                  {invoice.balanceDue > 0 && workspace.banks.length > 0 && (
                    <div className="mt-4">
                      <button type="button" onClick={() => setExpandedPayableId((current) => current === invoice.id ? null : invoice.id)} className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50">
                        {expandedPayableId === invoice.id ? 'Hide payment form' : 'Register payment'}
                      </button>
                      {expandedPayableId === invoice.id && (
                        <div className="mt-4">
                          <InvoicePaymentForm invoice={invoice} banks={workspace.banks} kind="payable" onSubmit={handlePayablePayment} />
                        </div>
                      )}
                    </div>
                  )}
                </div>
              ))}
            </div>
          </SectionCard>
        )}

        {activeTab === 'receivables' && (
          <SectionCard title="Accounts receivable" description="Collections tracked for delayed and insurance-based sales.">
            <div className="space-y-4">
              {workspace.receivables.length === 0 && (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                  No receivables have been created yet. Insurance-mode POS sales will appear here automatically.
                </div>
              )}
              {workspace.receivables.map((invoice) => (
                <div key={invoice.id} className="rounded-2xl border border-slate-200 p-5">
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-lg font-semibold text-slate-950">{invoice.documentNumber}</p>
                        <span className={`rounded-full border px-2.5 py-1 text-xs font-medium ${statusTone(invoice.status)}`}>{invoice.status}</span>
                      </div>
                      <p className="mt-2 text-sm text-slate-600">{invoice.counterpartyName}</p>
                      <p className="text-sm text-slate-500">Source: {invoice.sourceReference} • Due {invoice.dueDate}</p>
                    </div>
                    <div className="text-right">
                      <p className="text-xl font-bold text-slate-950">{formatCurrency(invoice.balanceDue)}</p>
                      <p className="text-sm text-slate-500">Collected {formatCurrency(invoice.settledAmount)} of {formatCurrency(invoice.totalAmount)}</p>
                    </div>
                  </div>
                  {invoice.balanceDue > 0 && workspace.banks.length > 0 && (
                    <div className="mt-4">
                      <button type="button" onClick={() => setExpandedReceivableId((current) => current === invoice.id ? null : invoice.id)} className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50">
                        {expandedReceivableId === invoice.id ? 'Hide collection form' : 'Register collection'}
                      </button>
                      {expandedReceivableId === invoice.id && (
                        <div className="mt-4">
                          <InvoicePaymentForm invoice={invoice} banks={workspace.banks} kind="receivable" onSubmit={handleReceivableCollection} />
                        </div>
                      )}
                    </div>
                  )}
                </div>
              ))}
            </div>
          </SectionCard>
        )}

        {activeTab === 'ledger' && (
          <div className="grid gap-6 xl:grid-cols-[0.85fr_1.15fr]">
            <SectionCard title="Chart of accounts" description="Seeded accounts used by automated finance postings.">
              <div className="space-y-3">
                {workspace.accounts.map((account) => (
                  <div key={account.id} className="flex items-center justify-between rounded-2xl border border-slate-200 px-4 py-3">
                    <div>
                      <p className="font-medium text-slate-950">{account.accountCode} - {account.accountName}</p>
                      <p className="text-sm text-slate-500">{account.accountCategory}</p>
                    </div>
                    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${account.active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500'}`}>
                      {account.active ? 'Active' : 'Inactive'}
                    </span>
                  </div>
                ))}
              </div>
            </SectionCard>

            <SectionCard title="Journal entries" description="System-generated entries for invoice creation and cash movements.">
              <div className="space-y-4">
                {workspace.journalEntries.map((entry: JournalEntry) => (
                  <div key={entry.id} className="rounded-2xl border border-slate-200 p-5">
                    <div className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
                      <div>
                        <p className="text-lg font-semibold text-slate-950">{entry.entryNumber}</p>
                        <p className="text-sm text-slate-500">{entry.description ?? 'No description'}</p>
                      </div>
                      <div className="text-right text-sm text-slate-500">
                        <p>{entry.entryDate}</p>
                        <p>{entry.referenceType ?? 'GENERAL'} #{entry.referenceId ?? '-'}</p>
                      </div>
                    </div>
                    <div className="mt-4 overflow-x-auto">
                      <table className="min-w-full text-sm">
                        <thead>
                          <tr className="border-b border-slate-100 text-left text-slate-500">
                            <th className="pb-2 pr-4 font-medium">Account</th>
                            <th className="pb-2 pr-4 font-medium">Debit</th>
                            <th className="pb-2 pr-4 font-medium">Credit</th>
                          </tr>
                        </thead>
                        <tbody>
                          {entry.lines.map((line, index) => (
                            <tr key={`${entry.id}-${index}`} className="border-b border-slate-50 last:border-b-0">
                              <td className="py-2 pr-4 text-slate-700">{line.accountCode} - {line.accountName}</td>
                              <td className="py-2 pr-4 text-slate-950">{formatCurrency(line.debitAmount)}</td>
                              <td className="py-2 pr-4 text-slate-950">{formatCurrency(line.creditAmount)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                ))}
              </div>
            </SectionCard>
          </div>
        )}

        <footer className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="grid gap-4 md:grid-cols-3">
            <div className="rounded-2xl bg-slate-50 p-4">
              <div className="mb-2 flex items-center gap-2 text-slate-900">
                <Wallet className="h-4 w-4" />
                Treasury ready
              </div>
              <p className="text-sm text-slate-500">Cash movements now change bank balances instead of staying in a mock reconciliation widget.</p>
            </div>
            <div className="rounded-2xl bg-slate-50 p-4">
              <div className="mb-2 flex items-center gap-2 text-slate-900">
                <Receipt className="h-4 w-4" />
                AP and AR linked
              </div>
              <p className="text-sm text-slate-500">Operational documents from purchases and POS now flow into finance and remain visible for accountants.</p>
            </div>
            <div className="rounded-2xl bg-slate-50 p-4">
              <div className="mb-2 flex items-center gap-2 text-slate-900">
                <Landmark className="h-4 w-4" />
                Ledger trail
              </div>
              <p className="text-sm text-slate-500">Every synced invoice and payment posts a matching journal entry to support auditability.</p>
            </div>
          </div>
        </footer>
      </div>
    </div>
  );
}
