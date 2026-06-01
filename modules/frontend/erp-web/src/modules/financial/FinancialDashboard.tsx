import React, { useEffect, useMemo, useState } from 'react';
import { AlertCircle, ArrowDownLeft, ArrowUpRight, Building2, ChevronDown, ChevronUp, Landmark, Loader2, Package, Receipt, RefreshCw, ShoppingCart, TrendingUp, Wallet, Menu, X, LogOut, CheckCircle2 } from 'lucide-react';
import { toast } from 'sonner';
import { financialApi, type BankAccount, type FinanceInvoice, type FinancialWorkspace, type JournalEntry, type Period, type PeriodKpi } from './financialApi';
import { useLogout } from '../auth/useLogout';
import FinancePOApproval from './components/FinancePOApproval';

type TabKey = 'overview' | 'banks' | 'payables' | 'receivables' | 'pos_invoices' | 'ledger' | 'po_approval';

const TRANSLATIONS = {
  ar: {
    loading: 'جاري تحميل مساحة العمل المالية...',
    errorTitle: 'مساحة العمل المالية غير متوفرة',
    errorDesc: 'لم يقم النظام بإرجاع أي بيانات. يرجى محاولة التحديث بعد تشغيل الخادم الخلفي.',
    commandCenter: 'مركز التحكم المالي',
    title: 'البنوك، الحسابات الدائنة والمدينة، ودفتر الأستاذ في مساحة عمل واحدة',
    subtitle: 'يقوم هذا القسم بمزامنة أوامر الشراء تلقائيًا إلى حسابات دائنة، ومبيعات نقاط البيع (بالتأمين) إلى حسابات مدينة، وترحيل قيود اليومية لإنشاء الفواتير وحركات النقدية.',
    refresh: 'تحديث مساحة العمل',
    refreshing: 'جاري التحديث...',
    bankLiquidity: 'السيولة البنكية',
    accountsTracked: '{count} حسابات متبعة',
    accountsPayable: 'الحسابات الدائنة (الموردين)',
    supplierInvoices: '{count} فواتير الموردين',
    accountsReceivable: 'الحسابات المدينة (العملاء)',
    receivableInvoices: '{count} فواتير عملاء مدينة',
    posInvoices: 'فواتير نقاط البيع (النقدي)',
    posInvoicesDesc: 'المبيعات النقدية المباشرة المسواة فورياً من أجهزة نقاط البيع والمسجلة في الخزينة والبنك.',
    noPosInvoices: 'لا توجد فواتير مبيعات نقدية مسجلة بعد.',
    generalLedger: 'دفتر الأستاذ العام',
    noDataYet: 'لا توجد بيانات بعد',
    overdueSummary: '{ap} مستحق دائن / {ar} مستحق مدين',
    overview: 'نظرة عامة',
    banks: 'البنوك',
    payables: 'الحسابات الدائنة',
    receivables: 'الحسابات المدينة',
    ledgerTab: 'دفتر الأستاذ العام',
    perfSnapshot: 'ملخص الأداء المالي',
    perfDesc: 'الأرصدة المباشرة من الجداول المحاسبية الجديدة ونقاط المزامنة التشغيلية.',
    periodDay: 'اليوم',
    periodWeek: 'هذا الأسبوع',
    periodMonth: 'هذا الشهر',
    totalSales: 'إجمالي المبيعات',
    totalCogs: 'تكلفة البضاعة المباعة',
    totalPurchases: 'إجمالي المشتريات',
    netIncome: 'صافي الربح التقديري',
    invoiceTable: 'فواتير المبيعات التفصيلية',
    invoiceTableDesc: 'جميع مبيعات الفترة المختارة مع تفاصيل كل سطر.',
    noInvoices: 'لا توجد مبيعات في هذه الفترة.',
    cogsTable: 'تفاصيل تكلفة البضاعة المباعة',
    cogsTableDesc: 'فواتير المبيعات مع تكاليف الوحدات المباعة بالسلبي.',
    purchasesTable: 'سجلات المشتريات',
    purchasesTableDesc: 'سجل المشتريات في الفترة المحددة.',
    netIncomeTable: 'تفاصيل صافي الربح',
    netIncomeTableDesc: 'المبيعات وتكلفة البضاعة المباعة مجتمعة لصافي الربح.',
    noPurchases: 'لا توجد مشتريات في هذه الفترة.',
    noCogs: 'لا توجد تكلفة بضاعة مباعة في هذه الفترة.',
    noNetIncome: 'لا توجد سجلات صافي الربح في هذه الفترة.',
    salesType: 'المبيعات',
    cogsType: 'تكلفة البضاعة المباعة',
    purchaseType: 'المشتريات',
    amountType: 'المبلغ',
    invoiceNum: 'رقم الفاتورة',
    invoiceDate: 'التاريخ',
    invoiceMethod: 'طريقة الدفع',
    invoiceItems: 'المنتجات',
    invoiceNet: 'صافي المبلغ',
    lineProduct: 'المنتج',
    lineQty: 'الكمية',
    linePrice: 'سعر الوحدة',
    lineTotal: 'الإجمالي',
    expandRows: 'عرض التفاصيل',
    collapseRows: 'إخفاء التفاصيل',
    monthSales: 'مبيعات هذا الشهر',
    monthPurchases: 'مشتريات هذا الشهر',
    netCashFlow: 'صافي الحركة النقدية',
    overdueExposure: 'إجمالي المتأخرات المستحقة',
    syncCoverage: 'نطاق المزامنة التلقائية',
    syncDesc: 'البيانات التي تتدفق حاليًا بشكل تلقائي إلى قسم المالية.',
    syncPO: 'أوامر الشراء المعتمدة والمكتملة تنشئ مستندات الحسابات الدائنة وقيود اليومية الخاصة بالمخزون والحسابات الدائنة.',
    syncPOS: 'مبيعات نقاط البيع القائمة على التأمين تنشئ مستندات الحسابات المدينة وقيود اليومية الخاصة بالعملاء والإيرادات.',
    syncBank: 'المدفوعات والتحصيلات البنكية تحدّث أرصدة الفواتير وتنشئ قيود نقدية مطابقة لها.',
    bankAccounts: 'الحسابات البنكية',
    bankDesc: 'أرصدة الخزينة المستخدمة في تسوية الحسابات الدائنة والمدينة.',
    available: 'المتاح',
    addBank: 'إضافة حساب بنكي',
    addBankDesc: 'إنشاء حسابات خزينة يمكن للمحاسبين استخدامها للتحصيل والصرف.',
    bankName: 'اسم البنك',
    accountName: 'اسم الحساب',
    accountNumber: 'رقم الحساب',
    iban: 'رقم الآيبان IBAN (اختياري)',
    openingBalance: 'الرصيد الافتتاحي',
    createAccount: 'إنشاء الحساب',
    creating: 'جاري الإنشاء...',
    bankCreated: 'تم إنشاء الحساب البنكي بنجاح.',
    bankCreateError: 'تعذر إنشاء الحساب البنكي.',
    apDesc: 'التزامات الموردين المزامنة من أوامر الشراء.',
    sourceDue: 'المصدر: {source} • تاريخ الاستحقاق {date}',
    paidOf: 'تم سداد {settled} من أصل {total}',
    hidePaymentForm: 'إخفاء نموذج السداد',
    registerPayment: 'تسجيل سداد',
    payablePaymentSuccess: 'تم تسجيل السداد للمورد بنجاح.',
    payablePaymentError: 'تعذر تسجيل السداد للمورد.',
    arDesc: 'التحصيلات المتبعة للمبيعات الآجلة والمبيعات القائمة على التأمين.',
    noReceivables: 'لم يتم إنشاء أي حسابات مدينة بعد. ستظهر مبيعات نقاط البيع القائمة على التأمين هنا تلقائيًا.',
    collectedOf: 'تم تحصيل {settled} من أصل {total}',
    hideCollectionForm: 'إخفاء نموذج التحصيل',
    registerCollection: 'تسجيل تحصيل',
    receivableSuccess: 'تم تسجيل التحصيل من العميل بنجاح.',
    receivableError: 'تعذر تسجيل التحصيل من العميل.',
    amount: 'المبلغ',
    selectBankError: 'يرجى اختيار حساب بنكي أولاً.',
    posting: 'جاري الترحيل...',
    postPayment: 'ترحيل السداد',
    postCollection: 'ترحيل التحصيل',
    chartOfAccounts: 'دليل الحسابات',
    chartDesc: 'الحسابات التأسيسية المستخدمة في الترحيلات المالية التلقائية.',
    active: 'نشط',
    inactive: 'غير نشط',
    journalEntries: 'قيود اليومية',
    journalDesc: 'القيود المنشأة تلقائيًا بواسطة النظام لإنشاء الفواتير والحركات النقدية.',
    noDescription: 'لا يوجد وصف',
    account: 'الحساب',
    debit: 'مدين',
    credit: 'دائن',
    treasuryReady: 'جاهزية الخزينة',
    treasuryReadyDesc: 'حركات النقدية تقوم الآن بتحديث أرصدة البنوك مباشرةً بدلاً من بقائها كبيانات افتراضية.',
    apArLinked: 'ربط الحسابات الدائنة والمدينة',
    apArLinkedDesc: 'المستندات التشغيلية للمشتريات ونقاط البيع تتدفق الآن إلى المالية وتظل مرئية للمحاسبين.',
    ledgerTrail: 'التتبع المحاسبي',
    ledgerTrailDesc: 'كل فاتورة أو دفعة متزامنة تقوم بترحيل قيد يومية مطابق لدعم قابلية التدقيق المالي.',
  },
  en: {
    loading: 'Loading finance workspace...',
    errorTitle: 'Financial workspace unavailable',
    errorDesc: 'The module did not return data. Try refreshing after the backend starts.',
    commandCenter: 'Finance Command Center',
    title: 'Banks, AP, AR, and ledger in one workspace',
    subtitle: 'This module now syncs purchase orders into payables, insurance-style POS sales into receivables, and posts journal entries for invoice creation and cash movements.',
    refresh: 'Refresh workspace',
    refreshing: 'Refreshing...',
    bankLiquidity: 'Bank liquidity',
    accountsTracked: '{count} accounts tracked',
    accountsPayable: 'Accounts payable',
    supplierInvoices: '{count} supplier invoices',
    accountsReceivable: 'Accounts receivable',
    receivableInvoices: 'Receivable invoices',
    posInvoices: 'POS Cash Invoices',
    posInvoicesDesc: 'Direct cash sales settled immediately from POS terminals and integrated into treasury.',
    noPosInvoices: 'No POS cash invoices recorded yet.',
    generalLedger: 'General ledger',
    noDataYet: 'No data yet',
    overdueSummary: '{ap} AP overdue / {ar} AR overdue',
    overview: 'Overview',
    banks: 'Banks',
    payables: 'Payables',
    receivables: 'Receivables',
    ledgerTab: 'General Ledger',
    perfSnapshot: 'Performance snapshot',
    perfDesc: 'Live balances from the new accounting tables and operational sync points.',
    periodDay: 'Today',
    periodWeek: 'This Week',
    periodMonth: 'This Month',
    totalSales: 'Total Sales',
    totalCogs: 'Cost of Goods Sold',
    totalPurchases: 'Total Procurements',
    netIncome: 'Net Income (est.)',
    invoiceTable: 'Sales Invoice Breakdown',
    invoiceTableDesc: 'All sales in the selected period with full line-item detail.',
    noInvoices: 'No sales found for this period.',
    cogsTable: 'COGS Breakdown',
    cogsTableDesc: 'Sales bills with negative cost values for sold goods.',
    purchasesTable: 'Procurement Records',
    purchasesTableDesc: 'Procurements for the selected period.',
    netIncomeTable: 'Net Income Breakdown',
    netIncomeTableDesc: 'Sales and COGS combined into a single record view.',
    noPurchases: 'No procurements found for this period.',
    noCogs: 'No cost-of-goods-sold records found for this period.',
    noNetIncome: 'No net income records found for this period.',
    salesType: 'Sales',
    cogsType: 'COGS',
    purchaseType: 'Purchase',
    amountType: 'Amount',
    invoiceNum: 'Invoice',
    invoiceDate: 'Date',
    invoiceMethod: 'Payment',
    invoiceItems: 'Items',
    invoiceNet: 'Net Amount',
    lineProduct: 'Product',
    lineQty: 'Qty',
    linePrice: 'Unit Price',
    lineTotal: 'Total',
    expandRows: 'Show details',
    collapseRows: 'Hide details',
    monthSales: 'This month sales',
    monthPurchases: 'This month purchases',
    netCashFlow: 'Net cash movement',
    overdueExposure: 'Overdue exposure',
    syncCoverage: 'Sync coverage',
    syncDesc: 'What is now flowing automatically into finance.',
    syncPO: 'Approved and completed purchase orders create AP documents and inventory-to-AP journal entries.',
    syncPOS: 'Insurance-based POS sales create AR documents and receivable-to-revenue journal entries.',
    syncBank: 'Bank payments and collections update invoice balances and generate matching cash journals.',
    bankAccounts: 'Bank accounts',
    bankDesc: 'Treasury balances used by AP and AR settlements.',
    available: 'Available',
    addBank: 'Add bank account',
    addBankDesc: 'Create treasury accounts that accountants can use for collections and disbursements.',
    bankName: 'Bank name',
    accountName: 'Account name',
    accountNumber: 'Account number',
    iban: 'IBAN (optional)',
    openingBalance: 'Opening balance',
    createAccount: 'Create account',
    creating: 'Creating...',
    bankCreated: 'Bank account created.',
    bankCreateError: 'Unable to create bank account.',
    apDesc: 'Supplier liabilities synced from purchase orders.',
    sourceDue: 'Source: {source} • Due {date}',
    paidOf: 'Paid {settled} of {total}',
    hidePaymentForm: 'Hide payment form',
    registerPayment: 'Register payment',
    payablePaymentSuccess: 'Payable payment posted.',
    payablePaymentError: 'Unable to post payable payment.',
    arDesc: 'Collections tracked for delayed and insurance-based sales.',
    noReceivables: 'No receivables have been created yet. Insurance-mode POS sales will appear here automatically.',
    collectedOf: 'Collected {settled} of {total}',
    hideCollectionForm: 'Hide collection form',
    registerCollection: 'Register collection',
    receivableSuccess: 'Receivable collection posted.',
    receivableError: 'Unable to post receivable collection.',
    amount: 'Amount',
    selectBankError: 'Select a bank account first.',
    posting: 'Posting...',
    postPayment: 'Post Payment',
    postCollection: 'Post Collection',
    chartOfAccounts: 'Chart of accounts',
    chartDesc: 'Seeded accounts used by automated finance postings.',
    active: 'Active',
    inactive: 'Inactive',
    journalEntries: 'Journal entries',
    journalDesc: 'System-generated entries for invoice creation and cash movements.',
    noDescription: 'No description',
    account: 'Account',
    debit: 'Debit',
    credit: 'Credit',
    treasuryReady: 'Treasury ready',
    treasuryReadyDesc: 'Cash movements now change bank balances instead of staying in a mock reconciliation widget.',
    apArLinked: 'AP and AR linked',
    apArLinkedDesc: 'Operational documents from purchases and POS now flow into finance and remain visible for accountants.',
    ledgerTrail: 'Ledger trail',
    ledgerTrailDesc: 'Every synced invoice and payment posts a matching journal entry to support auditability.',
  }
};

const currencyFormatters = {
  en: new Intl.NumberFormat('en-EG', {
    style: 'currency',
    currency: 'EGP',
    minimumFractionDigits: 2,
  }),
  ar: new Intl.NumberFormat('ar-EG', {
    style: 'currency',
    currency: 'EGP',
    minimumFractionDigits: 2,
  }),
};

const today = new Date().toISOString().slice(0, 10);

function formatCurrency(value: number, lang: 'en' | 'ar') {
  return currencyFormatters[lang].format(value ?? 0);
}

function formatStatus(status: string, lang: 'en' | 'ar') {
  if (lang === 'en') return status;
  switch (status) {
    case 'OVERDUE':
    case 'AP OVERDUE':
    case 'AR OVERDUE':
      return 'متأخر';
    case 'PAID':
      return 'مدفوع';
    case 'COLLECTED':
      return 'محصّل';
    case 'OPEN':
      return 'مفتوح';
    case 'PARTIALLY_PAID':
      return 'مدفوع جزئيًا';
    case 'PARTIALLY_COLLECTED':
      return 'محصل جزئيًا';
    case 'DRAFT':
      return 'مسودة';
    default:
      return status;
  }
}

function getPeriodStartDate(period: Period) {
  const today = new Date();
  if (period === 'day') {
    return new Date(today.getFullYear(), today.getMonth(), today.getDate());
  }
  if (period === 'week') {
    const start = new Date(today);
    start.setDate(today.getDate() - 6);
    return new Date(start.getFullYear(), start.getMonth(), start.getDate());
  }
  return new Date(today.getFullYear(), today.getMonth(), 1);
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
  lang,
  selected,
  onClick,
}: {
  title: string;
  value: string;
  subtitle: string;
  icon: React.ReactNode;
  accent: string;
  lang: 'en' | 'ar';
  selected?: boolean;
  onClick?: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`rounded-3xl border p-6 text-left shadow-sm transition ${
        selected ? 'border-slate-900/10 bg-slate-950 text-white shadow-lg' : 'border-slate-200 bg-white hover:border-slate-300'
      }`}
    >
      <div className="mb-4 flex items-start justify-between">
        <div>
          <p className={`text-sm uppercase ${lang === 'ar' ? '' : 'tracking-[0.2em]'} ${selected ? 'text-slate-200' : 'text-slate-500'}`}>{title}</p>
          <p className={`mt-3 text-3xl font-bold ${selected ? 'text-white' : 'text-slate-950'}`}>{value}</p>
        </div>
        <div className={`rounded-2xl p-3 shadow-sm ${accent}`}>{icon}</div>
      </div>
      <p className={`text-sm ${selected ? 'text-slate-300' : 'text-slate-500'}`}>{subtitle}</p>
    </button>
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
  lang,
  onSubmit,
}: {
  invoice: FinanceInvoice;
  banks: BankAccount[];
  kind: 'payable' | 'receivable';
  lang: 'en' | 'ar';
  onSubmit: (invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) => Promise<void>;
}) {
  const t = TRANSLATIONS[lang];
  const [amount, setAmount] = useState(String(invoice.balanceDue));
  const [bankAccountId, setBankAccountId] = useState(String(banks[0]?.id ?? ''));
  const [paymentDate, setPaymentDate] = useState(today);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!bankAccountId) {
      toast.error(t.selectBankError);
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
      <input type="number" min="0.01" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm" placeholder={t.amount} />
      <select value={bankAccountId} onChange={(e) => setBankAccountId(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm">
        {banks.map((bank) => (
          <option key={bank.id} value={bank.id}>
            {bank.bankName} - {bank.accountName}
          </option>
        ))}
      </select>
      <input type="date" value={paymentDate} onChange={(e) => setPaymentDate(e.target.value)} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm" />
      <button type="submit" disabled={submitting} className="rounded-xl bg-slate-950 px-4 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
        {submitting ? t.posting : kind === 'payable' ? t.postPayment : t.postCollection}
      </button>
    </form>
  );
}

export default function FinancialDashboard() {
  const [lang, setLang] = useState<'en' | 'ar'>('ar');
  const [workspace, setWorkspace] = useState<FinancialWorkspace | null>(null);
  const [activeTab, setActiveTab] = useState<TabKey>('overview');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [submittingBank, setSubmittingBank] = useState(false);
  const [expandedPayableId, setExpandedPayableId] = useState<string | null>(null);
  const [expandedReceivableId, setExpandedReceivableId] = useState<string | null>(null);
  const [expandedInvoiceId, setExpandedInvoiceId] = useState<string | null>(null);
  const [period, setPeriod] = useState<Period>('month');
  const [periodKpi, setPeriodKpi] = useState<PeriodKpi | null>(null);
  const [periodLoading, setPeriodLoading] = useState(false);
  const [selectedBreakdown, setSelectedBreakdown] = useState<'sales' | 'cogs' | 'purchases' | 'netIncome'>('sales');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [bankForm, setBankForm] = useState({
    bankName: '',
    accountName: '',
    accountNumber: '',
    iban: '',
    openingBalance: '0',
  });

  const t = TRANSLATIONS[lang];
  const logout = useLogout();

  async function loadWorkspace(showRefreshing = false) {
    if (showRefreshing) setRefreshing(true);
    else setLoading(true);
    try {
      const data = await financialApi.getWorkspace();
      setWorkspace(data);
    } catch (error: any) {
      toast.error(error?.message ?? (lang === 'ar' ? 'عذرًا، تعذر تحميل مساحة العمل المالية.' : 'Unable to load the financial workspace.'));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => {
    loadWorkspace();
  }, []);

  useEffect(() => {
    let cancelled = false;
    async function loadKpi() {
      setPeriodLoading(true);
      try {
        const kpi = await financialApi.getPeriodKpi(period);
        if (!cancelled) setPeriodKpi(kpi);
      } catch {
        // silently ignore — workspace data still usable
      } finally {
        if (!cancelled) setPeriodLoading(false);
      }
    }
    loadKpi();
    return () => { cancelled = true; };
  }, [period, workspace]);

  const overdueSummary = useMemo(() => {
    if (!workspace) return t.noDataYet;
    return t.overdueSummary
      .replace('{ap}', String(workspace.dashboard.overduePayablesCount))
      .replace('{ar}', String(workspace.dashboard.overdueReceivablesCount));
  }, [workspace, lang, t]);

  const filterReceivables = useMemo(() => {
    if (!workspace) return [];
    return workspace.receivables.filter((i) => i.priorityOrPayer !== 'RETAIL_CASH');
  }, [workspace]);

  const filterPosInvoices = useMemo(() => {
    if (!workspace) return [];
    return workspace.receivables.filter((i) => i.priorityOrPayer === 'RETAIL_CASH');
  }, [workspace]);

  const periodStartDate = useMemo(() => getPeriodStartDate(period), [period]);

  const purchaseRecords = useMemo(() => {
    if (!workspace) return [];
    return workspace.payables.filter((invoice) => {
      const issue = new Date(invoice.issueDate);
      return issue >= periodStartDate;
    });
  }, [workspace, periodStartDate]);

  const netIncomeRecords = useMemo(() => {
    if (!periodKpi) return [] as Array<{ id: string; invoiceNumber: string; date: string; type: 'sale' | 'cogs'; description: string; amount: number }>;
    const rows: Array<{ id: string; invoiceNumber: string; date: string; type: 'sale' | 'cogs'; description: string; amount: number }> = [];
    periodKpi.invoices.forEach((invoice) => {
      rows.push({
        id: `sale-${invoice.id}`,
        invoiceNumber: invoice.documentNumber,
        date: invoice.date,
        type: 'sale',
        description: lang === 'ar' ? 'مبيعات' : 'Sales',
        amount: invoice.netAmount,
      });
      invoice.lines.forEach((line, idx) => {
        rows.push({
          id: `cogs-${invoice.id}-${idx}`,
          invoiceNumber: invoice.documentNumber,
          date: invoice.date,
          type: 'cogs',
          description: line.productName,
          amount: -line.lineTotal,
        });
      });
    });
    return rows;
  }, [periodKpi, lang]);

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
      toast.success(t.bankCreated);
      setBankForm({ bankName: '', accountName: '', accountNumber: '', iban: '', openingBalance: '0' });
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? t.bankCreateError);
    } finally {
      setSubmittingBank(false);
    }
  }

  async function handlePayablePayment(invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) {
    try {
      await financialApi.registerPayablePayment(invoiceId, payload);
      toast.success(t.payablePaymentSuccess);
      setExpandedPayableId(null);
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? t.payablePaymentError);
    }
  }

  async function handleReceivableCollection(invoiceId: number, payload: { amount: number; bankAccountId: number; paymentDate: string; paymentMethod: string; referenceNumber?: string }) {
    try {
      await financialApi.registerReceivablePayment(invoiceId, payload);
      toast.success(t.receivableSuccess);
      setExpandedReceivableId(null);
      await loadWorkspace(true);
    } catch (error: any) {
      toast.error(error?.message ?? t.receivableError);
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f7fb]">
        <div className="flex items-center gap-3 rounded-2xl border border-slate-200 bg-white px-6 py-4 text-slate-700 shadow-sm">
          <Loader2 className="h-5 w-5 animate-spin" />
          {t.loading}
        </div>
      </div>
    );
  }

  if (!workspace) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f7fb] p-6">
        <div className="max-w-md rounded-3xl border border-rose-200 bg-white p-8 text-center shadow-sm">
          <AlertCircle className="mx-auto mb-4 h-10 w-10 text-rose-500" />
          <h1 className="text-xl font-semibold text-slate-950">{t.errorTitle}</h1>
          <p className="mt-2 text-sm text-slate-500">{t.errorDesc}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="flex h-screen bg-slate-50" dir={lang === 'ar' ? 'rtl' : 'ltr'}>
      {/* Sidebar */}
      <aside
        className={`bg-[#1e3a5f] text-white transition-all duration-300 ${
          sidebarOpen ? 'w-64' : 'w-0'
        } overflow-hidden flex-shrink-0`}
      >
        <div className="p-6">
          <h1 className="text-xl mb-8">{lang === 'ar' ? 'المالية' : 'Finance'}</h1>
          
          {/* Dashboard Overview */}
          <div className="mb-6">
            <h3 className="text-xs uppercase tracking-wider text-blue-300 mb-3">
              {lang === 'ar' ? 'نظرة عامة' : 'Overview'}
            </h3>
            <nav className="space-y-1">
              <button
                onClick={() => setActiveTab('overview')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'overview'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <TrendingUp className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'ملخص الأداء' : 'Performance'}</span>
              </button>
            </nav>
          </div>

          {/* Finance Management */}
          <div>
            <h3 className="text-xs uppercase tracking-wider text-blue-300 mb-3">
              {lang === 'ar' ? 'إدارة المالية' : 'Finance Management'}
            </h3>
            <nav className="space-y-1">
              <button
                onClick={() => setActiveTab('banks')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'banks'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <Building2 className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'البنوك' : 'Banks'}</span>
              </button>
              <button
                onClick={() => setActiveTab('payables')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'payables'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <ArrowDownLeft className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'الحسابات الدائنة' : 'Payables'}</span>
              </button>
              <button
                onClick={() => setActiveTab('receivables')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'receivables'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <ArrowUpRight className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'الحسابات المدينة' : 'Receivables'}</span>
              </button>
              <button
                onClick={() => setActiveTab('pos_invoices')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'pos_invoices'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <Receipt className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'فواتير المبيعات' : 'POS Invoices'}</span>
              </button>
              <button
                onClick={() => setActiveTab('ledger')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'ledger'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <Landmark className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'دفتر الأستاذ' : 'Ledger'}</span>
              </button>
              <button
                onClick={() => setActiveTab('po_approval')}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                  activeTab === 'po_approval'
                    ? 'bg-blue-600 text-white'
                    : 'text-blue-100 hover:bg-blue-900/50'
                }`}
              >
                <CheckCircle2 className="w-5 h-5" />
                <span className="text-sm">{lang === 'ar' ? 'اعتماد المشتريات' : 'PO Approval'}</span>
              </button>
            </nav>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* Top Navigation */}
        <header className="bg-white border-b border-slate-200 px-6 py-4 flex items-center justify-between">
          <div className="flex items-center gap-4">
            <button
              onClick={() => setSidebarOpen(!sidebarOpen)}
              className="p-2 hover:bg-slate-100 rounded-lg transition-colors"
            >
              {sidebarOpen ? (
                <X className="w-5 h-5 text-slate-600" />
              ) : (
                <Menu className="w-5 h-5 text-slate-600" />
              )}
            </button>
            <h1 className="text-2xl font-bold text-slate-950">{t.commandCenter}</h1>
          </div>
          
          <div className="flex items-center gap-4">
            <button
              type="button"
              onClick={() => setLang((l) => (l === 'ar' ? 'en' : 'ar'))}
              className="inline-flex items-center gap-2 rounded-2xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-800 shadow-sm transition hover:bg-slate-50"
            >
              🌐 {lang === 'ar' ? 'English' : 'العربية'}
            </button>
            <button type="button" onClick={() => loadWorkspace(true)} disabled={refreshing} className="inline-flex items-center gap-2 rounded-2xl bg-slate-950 px-5 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
              <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} />
              {refreshing ? t.refreshing : t.refresh}
            </button>
            <button
              type="button"
              onClick={logout}
              className="inline-flex items-center gap-2 rounded-2xl border border-rose-200 bg-white px-5 py-3 text-sm font-semibold text-rose-600 shadow-sm transition hover:bg-rose-50 focus:ring-2 focus:ring-rose-500"
              aria-label="Logout"
            >
              <LogOut className="h-4 w-4" />
              {lang === 'ar' ? 'خروج' : 'Logout'}
            </button>
          </div>
        </header>

        {/* Page Content */}
        <main className="flex-1 overflow-auto bg-[radial-gradient(circle_at_top,_#fef3c7,_transparent_28%),linear-gradient(180deg,_#f8fafc_0%,_#eef2ff_100%)]">
          <div className="p-6">
            {activeTab === 'overview' && (
              <div className="space-y-6">
                <div className="rounded-3xl border border-slate-200 bg-white/90 p-8 shadow-sm backdrop-blur">
                  <h2 className="text-3xl font-black text-slate-950 mb-2">{t.title}</h2>
                  <p className="text-base leading-7 text-slate-600 mb-6">{t.subtitle}</p>
                  
                  {/* Period switcher */}
                  <div className="flex gap-2">
                    {(['day', 'week', 'month'] as Period[]).map((p) => (
                      <button
                        key={p}
                        type="button"
                        onClick={() => setPeriod(p)}
                        className={`rounded-full px-5 py-2 text-sm font-semibold transition ${
                          period === p
                            ? 'bg-slate-950 text-white shadow'
                            : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                        }`}
                      >
                        {p === 'day' ? t.periodDay : p === 'week' ? t.periodWeek : t.periodMonth}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
                  <KpiCard title={t.bankLiquidity} value={formatCurrency(workspace.dashboard.totalBankBalance, lang)} subtitle={t.accountsTracked.replace('{count}', String(workspace.dashboard.bankAccountsCount))} icon={<Building2 className="h-5 w-5" />} accent="bg-gradient-to-br from-cyan-500 to-blue-600" lang={lang} />
                  <KpiCard title={t.accountsPayable} value={formatCurrency(workspace.dashboard.openPayables, lang)} subtitle={t.supplierInvoices.replace('{count}', String(workspace.payables.length))} icon={<ArrowDownLeft className="h-5 w-5" />} accent="bg-gradient-to-br from-rose-500 to-orange-500" lang={lang} />
                  <KpiCard title={t.accountsReceivable} value={formatCurrency(workspace.dashboard.openReceivables, lang)} subtitle={t.receivableInvoices.replace('{count}', String(filterReceivables.length))} icon={<ArrowUpRight className="h-5 w-5" />} accent="bg-gradient-to-br from-emerald-500 to-teal-600" lang={lang} />
                  <KpiCard title={t.generalLedger} value={String(workspace.dashboard.journalEntriesCount)} subtitle={overdueSummary} icon={<Landmark className="h-5 w-5" />} accent="bg-gradient-to-br from-amber-500 to-yellow-600" lang={lang} />
                </div>

                {/* Period KPI Cards */}
                <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
                  <KpiCard
                    title={t.totalSales}
                    value={periodKpi ? formatCurrency(periodKpi.totalSales, lang) : '—'}
                    subtitle={periodKpi ? `${periodKpi.invoices.length} ${lang === 'ar' ? 'فاتورة' : 'invoices'}` : ''}
                    icon={<TrendingUp className="h-5 w-5" />}
                    accent="bg-gradient-to-br from-emerald-500 to-teal-600"
                    lang={lang}
                    selected={selectedBreakdown === 'sales'}
                    onClick={() => setSelectedBreakdown('sales')}
                  />
                  <KpiCard
                    title={t.totalCogs}
                    value={periodKpi ? formatCurrency(periodKpi.totalCogs, lang) : '—'}
                    subtitle={lang === 'ar' ? 'مجموع تكلفة الوحدات المباعة' : 'Sum of unit costs sold'}
                    icon={<Package className="h-5 w-5" />}
                    accent="bg-gradient-to-br from-orange-500 to-rose-600"
                    lang={lang}
                    selected={selectedBreakdown === 'cogs'}
                    onClick={() => setSelectedBreakdown('cogs')}
                  />
                  <KpiCard
                    title={t.totalPurchases}
                    value={periodKpi ? formatCurrency(periodKpi.totalPurchases, lang) : '—'}
                    subtitle={lang === 'ar' ? 'فواتير الموردين في الفترة' : 'Supplier invoices in period'}
                    icon={<ShoppingCart className="h-5 w-5" />}
                    accent="bg-gradient-to-br from-blue-500 to-indigo-600"
                    lang={lang}
                    selected={selectedBreakdown === 'purchases'}
                    onClick={() => setSelectedBreakdown('purchases')}
                  />
                  <KpiCard
                    title={t.netIncome}
                    value={periodKpi ? formatCurrency(periodKpi.netIncome, lang) : '—'}
                    subtitle={lang === 'ar' ? 'المبيعات − التكلفة − المشتريات' : 'Sales − COGS − Purchases'}
                    icon={<Wallet className="h-5 w-5" />}
                    accent={periodKpi && periodKpi.netIncome >= 0 ? 'bg-gradient-to-br from-violet-600 to-purple-700' : 'bg-gradient-to-br from-slate-600 to-slate-800'}
                    lang={lang}
                    selected={selectedBreakdown === 'netIncome'}
                    onClick={() => setSelectedBreakdown('netIncome')}
                  />
                </div>

                {/* Invoice breakdown table */}
                <SectionCard
                  title={
                    selectedBreakdown === 'sales'
                      ? t.invoiceTable
                      : selectedBreakdown === 'cogs'
                      ? t.cogsTable
                      : selectedBreakdown === 'purchases'
                      ? t.purchasesTable
                      : t.netIncomeTable
                  }
                  description={
                    selectedBreakdown === 'sales'
                      ? t.invoiceTableDesc
                      : selectedBreakdown === 'cogs'
                      ? t.cogsTableDesc
                      : selectedBreakdown === 'purchases'
                      ? t.purchasesTableDesc
                      : t.netIncomeTableDesc
                  }
                >
                  {periodLoading && !periodKpi && (
                    <div className="flex items-center gap-3 py-6 text-sm text-slate-500">
                      <Loader2 className="h-4 w-4 animate-spin" /> {lang === 'ar' ? 'جاري تحميل البيانات...' : 'Loading data...'}
                    </div>
                  )}

                  {selectedBreakdown === 'sales' && (
                    <>
                      {periodKpi && periodKpi.invoices.length === 0 && (
                        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                          {t.noInvoices}
                        </div>
                      )}
                      {periodKpi && periodKpi.invoices.length > 0 && (
                        <div className="overflow-x-auto">
                          <table className="w-full text-sm">
                            <thead>
                              <tr className="border-b border-slate-100">
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceNum}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceDate}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceMethod}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceItems}</th>
                                <th className="pb-3 text-end font-semibold text-slate-600">{t.invoiceNet}</th>
                                <th className="pb-3 text-end font-semibold text-slate-600"></th>
                              </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-100">
                              {periodKpi.invoices.map((inv) => (
                                <React.Fragment key={inv.id}>
                                  <tr className="hover:bg-slate-50/60 transition">
                                    <td className="py-3 font-mono text-xs text-slate-700">{inv.documentNumber}</td>
                                    <td className="py-3 text-slate-600">{inv.date}</td>
                                    <td className="py-3">
                                      <span className="rounded-full bg-emerald-50 border border-emerald-200 px-2 py-0.5 text-xs font-semibold text-emerald-700">
                                        {inv.paymentMethod === 'CASH' ? (lang === 'ar' ? 'نقدي' : 'Cash') : inv.paymentMethod}
                                      </span>
                                    </td>
                                    <td className="py-3 text-slate-600">{inv.itemCount} {lang === 'ar' ? 'صنف' : 'items'}</td>
                                    <td className="py-3 text-end font-bold text-slate-950">{formatCurrency(inv.netAmount, lang)}</td>
                                    <td className="py-3 text-end">
                                      {inv.lines.length > 0 && (
                                        <button
                                          type="button"
                                          onClick={() => setExpandedInvoiceId((cur) => cur === inv.id ? null : inv.id)}
                                          className="flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-600 transition hover:bg-slate-100 ms-auto"
                                        >
                                          {expandedInvoiceId === inv.id ? <><ChevronUp className="h-3 w-3" />{t.collapseRows}</> : <><ChevronDown className="h-3 w-3" />{t.expandRows}</>}
                                        </button>
                                      )}
                                    </td>
                                  </tr>
                                  {expandedInvoiceId === inv.id && inv.lines.map((line, idx) => (
                                    <tr key={idx} className="bg-slate-50/80">
                                      <td colSpan={2} className="py-2 ps-8 text-slate-500 italic">{line.productName}</td>
                                      <td className="py-2 text-slate-500">{t.lineQty}: {line.quantity}</td>
                                      <td className="py-2 text-slate-500">{t.linePrice}: {formatCurrency(line.unitPrice, lang)}</td>
                                      <td className="py-2 text-end font-semibold text-slate-700">{formatCurrency(line.lineTotal, lang)}</td>
                                      <td />
                                    </tr>
                                  ))}
                                </React.Fragment>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </>
                  )}

                  {selectedBreakdown === 'cogs' && (
                    <>
                      {periodKpi && periodKpi.invoices.length === 0 && (
                        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                          {t.noCogs}
                        </div>
                      )}
                      {periodKpi && periodKpi.invoices.length > 0 && (
                        <div className="overflow-x-auto">
                          <table className="w-full text-sm">
                            <thead>
                              <tr className="border-b border-slate-100">
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceNum}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceDate}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.lineProduct}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.lineQty}</th>
                                <th className="pb-3 text-end font-semibold text-slate-600">{t.amountType}</th>
                              </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-100">
                              {periodKpi.invoices.flatMap((inv) => inv.lines.map((line, idx) => (
                                <tr key={`${inv.id}-${idx}`} className="hover:bg-slate-50/60 transition">
                                  <td className="py-3 font-mono text-xs text-slate-700">{inv.documentNumber}</td>
                                  <td className="py-3 text-slate-600">{inv.date}</td>
                                  <td className="py-3 text-slate-600">{line.productName}</td>
                                  <td className="py-3 text-slate-600">{line.quantity}</td>
                                  <td className="py-3 text-end font-semibold text-rose-700">{formatCurrency(-line.lineTotal, lang)}</td>
                                </tr>
                              )))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </>
                  )}

                  {selectedBreakdown === 'purchases' && (
                    <>
                      {purchaseRecords.length === 0 && (
                        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                          {t.noPurchases}
                        </div>
                      )}
                      {purchaseRecords.length > 0 && (
                        <div className="overflow-x-auto">
                          <table className="w-full text-sm">
                            <thead>
                              <tr className="border-b border-slate-100">
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceNum}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceDate}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{lang === 'ar' ? 'المورد' : 'Supplier'}</th>
                                <th className="pb-3 text-end font-semibold text-slate-600">{t.amountType}</th>
                              </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-100">
                              {purchaseRecords.map((invoice) => (
                                <tr key={invoice.id} className="hover:bg-slate-50/60 transition">
                                  <td className="py-3 font-mono text-xs text-slate-700">{invoice.documentNumber}</td>
                                  <td className="py-3 text-slate-600">{invoice.issueDate}</td>
                                  <td className="py-3 text-slate-600">{invoice.counterpartyName}</td>
                                  <td className="py-3 text-end font-semibold text-slate-950">{formatCurrency(invoice.totalAmount, lang)}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </>
                  )}

                  {selectedBreakdown === 'netIncome' && (
                    <>
                      {netIncomeRecords.length === 0 && (
                        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                          {t.noNetIncome}
                        </div>
                      )}
                      {netIncomeRecords.length > 0 && (
                        <div className="overflow-x-auto">
                          <table className="w-full text-sm">
                            <thead>
                              <tr className="border-b border-slate-100">
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceNum}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{t.invoiceDate}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{lang === 'ar' ? 'النوع' : 'Type'}</th>
                                <th className="pb-3 text-start font-semibold text-slate-600">{lang === 'ar' ? 'الوصف' : 'Description'}</th>
                                <th className="pb-3 text-end font-semibold text-slate-600">{t.amountType}</th>
                              </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-100">
                              {netIncomeRecords.map((record) => (
                                <tr key={record.id} className="hover:bg-slate-50/60 transition">
                                  <td className="py-3 font-mono text-xs text-slate-700">{record.invoiceNumber}</td>
                                  <td className="py-3 text-slate-600">{record.date}</td>
                                  <td className="py-3 text-slate-600">{record.type === 'sale' ? t.salesType : t.cogsType}</td>
                                  <td className="py-3 text-slate-600">{record.description}</td>
                                  <td className={`py-3 text-end font-semibold ${record.amount < 0 ? 'text-rose-700' : 'text-slate-950'}`}>
                                    {formatCurrency(record.amount, lang)}
                                  </td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </>
                  )}
                </SectionCard>
              </div>
            )}

            {activeTab === 'banks' && (
              <div className="grid gap-6 xl:grid-cols-[1.15fr_0.85fr]">
            <SectionCard title={t.bankAccounts} description={t.bankDesc}>
              <div className="space-y-4">
                {workspace.banks.map((bank) => (
                  <div key={bank.id} className="rounded-2xl border border-slate-200 p-5">
                    <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
                      <div>
                        <p className="text-lg font-semibold text-slate-950">{bank.bankName}</p>
                        <p className="text-sm text-slate-500">{bank.accountName} • {bank.accountNumber}</p>
                      </div>
                      <div className="text-end">
                        <p className="text-2xl font-bold text-slate-950">{formatCurrency(bank.currentBalance, lang)}</p>
                        <p className="text-sm text-slate-500">{t.available} {formatCurrency(bank.availableBalance, lang)}</p>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </SectionCard>

            <SectionCard title={t.addBank} description={t.addBankDesc}>
              <form onSubmit={handleCreateBank} className="space-y-4">
                <input value={bankForm.bankName} onChange={(e) => setBankForm((s) => ({ ...s, bankName: e.target.value }))} placeholder={t.bankName} className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.accountName} onChange={(e) => setBankForm((s) => ({ ...s, accountName: e.target.value }))} placeholder={t.accountName} className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.accountNumber} onChange={(e) => setBankForm((s) => ({ ...s, accountNumber: e.target.value }))} placeholder={t.accountNumber} className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.iban} onChange={(e) => setBankForm((s) => ({ ...s, iban: e.target.value }))} placeholder={t.iban} className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <input value={bankForm.openingBalance} onChange={(e) => setBankForm((s) => ({ ...s, openingBalance: e.target.value }))} type="number" step="0.01" placeholder={t.openingBalance} className="w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm" />
                <button type="submit" disabled={submittingBank} className="w-full rounded-2xl bg-slate-950 px-4 py-3 text-sm font-medium text-white transition hover:bg-slate-800 disabled:opacity-60">
                  {submittingBank ? t.creating : t.createAccount}
                </button>
              </form>
            </SectionCard>
          </div>
        )}

        {activeTab === 'payables' && (
          <SectionCard title={t.accountsPayable} description={t.apDesc}>
            <div className="space-y-4">
              {workspace.payables.map((invoice) => (
                <div key={invoice.id} className="rounded-2xl border border-slate-200 p-5">
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-lg font-semibold text-slate-950">{invoice.documentNumber}</p>
                        <span className={`rounded-full border px-2.5 py-1 text-xs font-medium ${statusTone(invoice.status)}`}>{formatStatus(invoice.status, lang)}</span>
                      </div>
                      <p className="mt-2 text-sm text-slate-600">{invoice.counterpartyName}</p>
                      <p className="text-sm text-slate-500">{t.sourceDue.replace('{source}', invoice.sourceReference).replace('{date}', invoice.dueDate)}</p>
                    </div>
                    <div className="text-end">
                      <p className="text-xl font-bold text-slate-950">{formatCurrency(invoice.balanceDue, lang)}</p>
                      <p className="text-sm text-slate-500">{t.paidOf.replace('{settled}', formatCurrency(invoice.settledAmount, lang)).replace('{total}', formatCurrency(invoice.totalAmount, lang))}</p>
                    </div>
                  </div>
                  {invoice.balanceDue > 0 && workspace.banks.length > 0 && (
                    <div className="mt-4">
                      <button type="button" onClick={() => setExpandedPayableId((current) => (current === invoice.id ? null : invoice.id))} className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50">
                        {expandedPayableId === invoice.id ? t.hidePaymentForm : t.registerPayment}
                      </button>
                      {expandedPayableId === invoice.id && (
                        <div className="mt-4">
                          <InvoicePaymentForm invoice={invoice} banks={workspace.banks} kind="payable" lang={lang} onSubmit={handlePayablePayment} />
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
          <SectionCard title={t.accountsReceivable} description={t.arDesc}>
            <div className="space-y-4">
              {filterReceivables.length === 0 && (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                  {t.noReceivables}
                </div>
              )}
              {filterReceivables.map((invoice) => (
                <div key={invoice.id} className="rounded-2xl border border-slate-200 p-5">
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-lg font-semibold text-slate-950">{invoice.documentNumber}</p>
                        <span className={`rounded-full border px-2.5 py-1 text-xs font-medium ${statusTone(invoice.status)}`}>{formatStatus(invoice.status, lang)}</span>
                      </div>
                      <p className="mt-2 text-sm text-slate-600">{invoice.counterpartyName}</p>
                      <p className="text-sm text-slate-500">{t.sourceDue.replace('{source}', invoice.sourceReference).replace('{date}', invoice.dueDate)}</p>
                    </div>
                    <div className="text-end">
                      <p className="text-xl font-bold text-slate-950">{formatCurrency(invoice.balanceDue, lang)}</p>
                      <p className="text-sm text-slate-500">{t.collectedOf.replace('{settled}', formatCurrency(invoice.settledAmount, lang)).replace('{total}', formatCurrency(invoice.totalAmount, lang))}</p>
                    </div>
                  </div>
                  {invoice.balanceDue > 0 && workspace.banks.length > 0 && (
                    <div className="mt-4">
                      <button type="button" onClick={() => setExpandedReceivableId((current) => (current === invoice.id ? null : invoice.id))} className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50">
                        {expandedReceivableId === invoice.id ? t.hideCollectionForm : t.registerCollection}
                      </button>
                      {expandedReceivableId === invoice.id && (
                        <div className="mt-4">
                          <InvoicePaymentForm invoice={invoice} banks={workspace.banks} kind="receivable" lang={lang} onSubmit={handleReceivableCollection} />
                        </div>
                      )}
                    </div>
                  )}
                </div>
              ))}
            </div>
          </SectionCard>
        )}

        {activeTab === 'pos_invoices' && (
          <SectionCard title={t.posInvoices} description={t.posInvoicesDesc}>
            <div className="space-y-4">
              {filterPosInvoices.length === 0 && (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-sm text-slate-500">
                  {t.noPosInvoices}
                </div>
              )}
              {filterPosInvoices.map((invoice) => (
                <div key={invoice.id} className="rounded-2xl border border-slate-200 p-5 bg-emerald-50/10 border-emerald-100">
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-lg font-semibold text-slate-950">{invoice.documentNumber}</p>
                        <span className="rounded-full border border-emerald-200 bg-emerald-50 text-emerald-700 px-2.5 py-1 text-xs font-semibold">
                          {lang === 'ar' ? 'مسوى نقداً بالكامل' : 'FULLY CASH SETTLED'}
                        </span>
                      </div>
                      <p className="mt-2 text-sm font-semibold text-slate-600">{invoice.counterpartyName}</p>
                      <p className="text-sm text-slate-500">
                        {lang === 'ar' 
                          ? `رقم العملية: ${invoice.sourceReference} • التاريخ: ${invoice.issueDate}` 
                          : `Ref: ${invoice.sourceReference} • Date: ${invoice.issueDate}`}
                      </p>
                    </div>
                    <div className="text-end">
                      <p className="text-2xl font-black text-emerald-700">{formatCurrency(invoice.totalAmount, lang)}</p>
                      <p className="text-xs text-slate-400 mt-1">
                        {lang === 'ar' ? 'تمت تسويته مباشرة في الخزينة والبنك' : 'Settled directly to bank treasury'}
                      </p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </SectionCard>
        )}

        {activeTab === 'ledger' && (
          <div className="grid gap-6 xl:grid-cols-[0.85fr_1.15fr]">
            <SectionCard title={t.chartOfAccounts} description={t.chartDesc}>
              <div className="space-y-3">
                {workspace.accounts.map((account) => (
                  <div key={account.id} className="flex items-center justify-between rounded-2xl border border-slate-200 px-4 py-3">
                    <div>
                      <p className="font-medium text-slate-950">{account.accountCode} - {account.accountName}</p>
                      <p className="text-sm text-slate-500">{account.accountCategory}</p>
                    </div>
                    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${account.active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500'}`}>
                      {account.active ? t.active : t.inactive}
                    </span>
                  </div>
                ))}
              </div>
            </SectionCard>

            <SectionCard title={t.journalEntries} description={t.journalDesc}>
              <div className="space-y-4">
                {workspace.journalEntries.map((entry: JournalEntry) => (
                  <div key={entry.id} className="rounded-2xl border border-slate-200 p-5">
                    <div className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
                      <div>
                        <p className="text-lg font-semibold text-slate-950">{entry.entryNumber}</p>
                        <p className="text-sm text-slate-500">{entry.description ?? t.noDescription}</p>
                      </div>
                      <div className="text-end text-sm text-slate-500">
                        <p>{entry.entryDate}</p>
                        <p>{entry.referenceType ?? 'GENERAL'} #{entry.referenceId ?? '-'}</p>
                      </div>
                    </div>
                    <div className="mt-4 overflow-x-auto">
                      <table className="min-w-full text-sm">
                        <thead>
                          <tr className="border-b border-slate-100 text-start text-slate-500">
                            <th className="pb-2 pe-4 font-medium">{t.account}</th>
                            <th className="pb-2 pe-4 font-medium">{t.debit}</th>
                            <th className="pb-2 pe-4 font-medium">{t.credit}</th>
                          </tr>
                        </thead>
                        <tbody>
                          {entry.lines.map((line, index) => (
                            <tr key={`${entry.id}-${index}`} className="border-b border-slate-50 last:border-b-0">
                              <td className="py-2 pe-4 text-slate-700">{line.accountCode} - {line.accountName}</td>
                              <td className="py-2 pe-4 text-slate-950">{formatCurrency(line.debitAmount, lang)}</td>
                              <td className="py-2 pe-4 text-slate-950">{formatCurrency(line.creditAmount, lang)}</td>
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

        {activeTab === 'po_approval' && <FinancePOApproval />}
            {/* Footer */}
            <footer className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm mt-6">
              <div className="grid gap-4 md:grid-cols-3">
                <div className="rounded-2xl bg-slate-50 p-4">
                  <div className="mb-2 flex items-center gap-2 text-slate-900">
                    <Wallet className="h-4 w-4" />
                    {t.treasuryReady}
                  </div>
                  <p className="text-sm text-slate-500">{t.treasuryReadyDesc}</p>
                </div>
                <div className="rounded-2xl bg-slate-50 p-4">
                  <div className="mb-2 flex items-center gap-2 text-slate-900">
                    <Receipt className="h-4 w-4" />
                    {t.apArLinked}
                  </div>
                  <p className="text-sm text-slate-500">{t.apArLinkedDesc}</p>
                </div>
                <div className="rounded-2xl bg-slate-50 p-4">
                  <div className="mb-2 flex items-center gap-2 text-slate-900">
                    <Landmark className="h-4 w-4" />
                    {t.ledgerTrail}
                  </div>
                  <p className="text-sm text-slate-500">{t.ledgerTrailDesc}</p>
                </div>
              </div>
            </footer>
          </div>
        </main>
      </div>
    </div>
  );
}

