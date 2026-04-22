import { useMemo, useState } from 'react';
import {
  FileText,
  Download,
  Filter,
  TrendingUp,
  TrendingDown,
  Package,
  DollarSign,
  Clock,
  CheckCircle,
  AlertTriangle,
  Truck,
  ShieldCheck,
  PackageCheck,
  PackageX,
  BarChart3,
  Star,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  LineChart,
  Line,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  RadarChart,
  PolarGrid,
  PolarAngleAxis,
  PolarRadiusAxis,
  Radar,
} from 'recharts';

// =====================================================================
// Types for the four report sections — ready for the real backend API.
// =====================================================================

/**
 * أداء الموردين — Supplier Performance.
 * Populated from: GET /api/purchases/reports/supplier-performance?period=...
 */
interface SupplierPerformanceRow {
  supplierId: number | string;
  supplierName: string;
  /** عدد أوامر الشراء المنفذة في الفترة */
  totalOrders: number;
  /** متوسط وقت التسليم بالأيام */
  avgLeadTimeDays: number;
  /** نسبة التسليم في الموعد % */
  onTimeRate: number;
  /** نسبة تنفيذ الطلب (الكمية المستلمة ÷ المطلوبة) % */
  fulfillmentRate: number;
  /** نسبة القبول (الجودة) % */
  qualityAcceptance: number;
  /** تقييم كلي من ٥ */
  reliabilityScore: number;
  /** تصنيف نصي */
  rating: 'ممتاز' | 'جيد جداً' | 'جيد' | 'يحتاج مراجعة';
}

/**
 * تباين أسعار الشراء — Purchase Price Variance.
 * Populated from: GET /api/purchases/reports/price-variance?period=...
 */
interface PriceVariancePoint {
  /** الشهر (قصير) */
  month: string;
  price: number;
}
interface PriceVarianceRow {
  productId: number | string;
  productName: string;
  /** Drug-class label */
  category: string;
  /** آخر سعر شراء */
  currentPrice: number;
  /** متوسط السعر في الفترة */
  avgPrice: number;
  /** نسبة التغير مقابل السعر الأدنى خلال الفترة */
  variancePct: number;
  /** سلسلة زمنية للأسعار (شهر بشهر) */
  history: PriceVariancePoint[];
}

/**
 * أفضل فئات الشراء — Top Purchased Categories.
 * Populated from: GET /api/purchases/reports/top-categories?period=...
 */
interface CategorySpendRow {
  category: string;
  spend: number;
  ordersCount: number;
  /** % من إجمالي الإنفاق */
  sharePct: number;
  /** اتجاه الإنفاق مقارنة بالفترة السابقة */
  trend: 'up' | 'down' | 'flat';
  /** نسبة التغير % */
  changePct: number;
  color: string;
}

/**
 * طلبات قيد التنفيذ مقابل المستلمة — Pending vs. Received Orders.
 * Populated from: GET /api/purchases/reports/pipeline?period=...
 */
interface PipelineSummary {
  draft: number;
  pending: number;
  confirmed: number;
  partiallyReceived: number;
  fullyReceived: number;
  cancelled: number;
  overdue: number;
  totalValue: number;
  receivedValue: number;
}
interface PipelineRow {
  poNumber: string;
  supplierName: string;
  orderDate: string;
  expectedDate: string;
  status:
    | 'مسودة'
    | 'قيد الانتظار'
    | 'مؤكد'
    | 'تم الاستلام جزئياً'
    | 'تم الاستلام'
    | 'ملغي'
    | 'متأخر';
  totalItems: number;
  receivedItems: number;
  totalValue: number;
}

// =====================================================================
// MOCK DATA — replace each constant with the API response once wired.
// =====================================================================

const MOCK_SUPPLIER_PERFORMANCE: SupplierPerformanceRow[] = [
  {
    supplierId: 'SUP-001',
    supplierName: 'شركة فاركو للأدوية',
    totalOrders: 48,
    avgLeadTimeDays: 2.4,
    onTimeRate: 96,
    fulfillmentRate: 98,
    qualityAcceptance: 97,
    reliabilityScore: 4.8,
    rating: 'ممتاز',
  },
  {
    supplierId: 'SUP-002',
    supplierName: 'المصرية للصناعات الدوائية (EIPICO)',
    totalOrders: 42,
    avgLeadTimeDays: 3.1,
    onTimeRate: 92,
    fulfillmentRate: 95,
    qualityAcceptance: 94,
    reliabilityScore: 4.6,
    rating: 'ممتاز',
  },
  {
    supplierId: 'SUP-003',
    supplierName: 'جلاكسو سميث كلاين مصر',
    totalOrders: 35,
    avgLeadTimeDays: 3.8,
    onTimeRate: 89,
    fulfillmentRate: 93,
    qualityAcceptance: 96,
    reliabilityScore: 4.4,
    rating: 'جيد جداً',
  },
  {
    supplierId: 'SUP-004',
    supplierName: 'نوفارتس فارما',
    totalOrders: 28,
    avgLeadTimeDays: 4.2,
    onTimeRate: 85,
    fulfillmentRate: 90,
    qualityAcceptance: 95,
    reliabilityScore: 4.2,
    rating: 'جيد جداً',
  },
  {
    supplierId: 'SUP-005',
    supplierName: 'فايزر مصر',
    totalOrders: 22,
    avgLeadTimeDays: 4.8,
    onTimeRate: 82,
    fulfillmentRate: 88,
    qualityAcceptance: 92,
    reliabilityScore: 4.0,
    rating: 'جيد',
  },
  {
    supplierId: 'SUP-006',
    supplierName: 'مؤسسة الدواء الوطنية',
    totalOrders: 18,
    avgLeadTimeDays: 6.1,
    onTimeRate: 71,
    fulfillmentRate: 80,
    qualityAcceptance: 86,
    reliabilityScore: 3.4,
    rating: 'يحتاج مراجعة',
  },
];

const MOCK_PRICE_VARIANCE: PriceVarianceRow[] = [
  {
    productId: 'S1',
    productName: 'بانادول أقراص ٥٠٠ مجم',
    category: 'مسكنات',
    currentPrice: 14.5,
    avgPrice: 13.8,
    variancePct: 7.4,
    history: [
      { month: 'يناير', price: 13.5 },
      { month: 'فبراير', price: 13.7 },
      { month: 'مارس', price: 13.6 },
      { month: 'أبريل', price: 13.9 },
      { month: 'مايو', price: 14.2 },
      { month: 'يونيو', price: 14.5 },
    ],
  },
  {
    productId: 'S2',
    productName: 'أوجمنتين ٦٢٥ شراب',
    category: 'مضادات حيوية',
    currentPrice: 78.0,
    avgPrice: 72.3,
    variancePct: 11.5,
    history: [
      { month: 'يناير', price: 70 },
      { month: 'فبراير', price: 71 },
      { month: 'مارس', price: 72 },
      { month: 'أبريل', price: 74 },
      { month: 'مايو', price: 76 },
      { month: 'يونيو', price: 78 },
    ],
  },
  {
    productId: 'S3',
    productName: 'إنسولين لانتوس سولوستار',
    category: 'أدوية مزمنة',
    currentPrice: 425.0,
    avgPrice: 418.6,
    variancePct: 2.9,
    history: [
      { month: 'يناير', price: 415 },
      { month: 'فبراير', price: 416 },
      { month: 'مارس', price: 418 },
      { month: 'أبريل', price: 420 },
      { month: 'مايو', price: 418 },
      { month: 'يونيو', price: 425 },
    ],
  },
  {
    productId: 'S4',
    productName: 'كونكور ٥ مجم',
    category: 'أدوية القلب',
    currentPrice: 58.5,
    avgPrice: 55.9,
    variancePct: 6.3,
    history: [
      { month: 'يناير', price: 55 },
      { month: 'فبراير', price: 55.5 },
      { month: 'مارس', price: 56 },
      { month: 'أبريل', price: 56.3 },
      { month: 'مايو', price: 57.8 },
      { month: 'يونيو', price: 58.5 },
    ],
  },
  {
    productId: 'S5',
    productName: 'فيتامين د ٥٠٠٠٠ وحدة',
    category: 'فيتامينات',
    currentPrice: 32.0,
    avgPrice: 33.5,
    variancePct: -4.5,
    history: [
      { month: 'يناير', price: 34 },
      { month: 'فبراير', price: 34 },
      { month: 'مارس', price: 33.5 },
      { month: 'أبريل', price: 33 },
      { month: 'مايو', price: 32.5 },
      { month: 'يونيو', price: 32 },
    ],
  },
];

const MOCK_CATEGORY_SPEND: CategorySpendRow[] = [
  {
    category: 'المضادات الحيوية',
    spend: 2450000,
    ordersCount: 58,
    sharePct: 29,
    trend: 'up',
    changePct: 12.4,
    color: '#3b82f6',
  },
  {
    category: 'الأدوية المزمنة (سكر / ضغط)',
    spend: 2120000,
    ordersCount: 46,
    sharePct: 25,
    trend: 'up',
    changePct: 6.1,
    color: '#8b5cf6',
  },
  {
    category: 'المسكنات ومضادات الالتهاب',
    spend: 1690000,
    ordersCount: 71,
    sharePct: 20,
    trend: 'flat',
    changePct: 0.8,
    color: '#10b981',
  },
  {
    category: 'فيتامينات ومكملات',
    spend: 1020000,
    ordersCount: 39,
    sharePct: 12,
    trend: 'down',
    changePct: -3.2,
    color: '#f59e0b',
  },
  {
    category: 'مستحضرات الجلدية',
    spend: 520000,
    ordersCount: 22,
    sharePct: 6,
    trend: 'up',
    changePct: 4.7,
    color: '#ec4899',
  },
  {
    category: 'أخرى',
    spend: 650000,
    ordersCount: 18,
    sharePct: 8,
    trend: 'flat',
    changePct: 0.3,
    color: '#6b7280',
  },
];

const MOCK_PIPELINE_SUMMARY: PipelineSummary = {
  draft: 6,
  pending: 14,
  confirmed: 21,
  partiallyReceived: 9,
  fullyReceived: 62,
  cancelled: 3,
  overdue: 4,
  totalValue: 9_820_000,
  receivedValue: 6_480_000,
};

const MOCK_PIPELINE_ROWS: PipelineRow[] = [
  {
    poNumber: 'PO-2026-0142',
    supplierName: 'شركة فاركو للأدوية',
    orderDate: '٢٠٢٦/٠٤/١٠',
    expectedDate: '٢٠٢٦/٠٤/١٤',
    status: 'تم الاستلام',
    totalItems: 24,
    receivedItems: 24,
    totalValue: 185_000,
  },
  {
    poNumber: 'PO-2026-0143',
    supplierName: 'EIPICO',
    orderDate: '٢٠٢٦/٠٤/١١',
    expectedDate: '٢٠٢٦/٠٤/١٥',
    status: 'تم الاستلام جزئياً',
    totalItems: 18,
    receivedItems: 11,
    totalValue: 142_500,
  },
  {
    poNumber: 'PO-2026-0144',
    supplierName: 'جلاكسو سميث كلاين',
    orderDate: '٢٠٢٦/٠٤/١٢',
    expectedDate: '٢٠٢٦/٠٤/١٦',
    status: 'مؤكد',
    totalItems: 32,
    receivedItems: 0,
    totalValue: 310_200,
  },
  {
    poNumber: 'PO-2026-0145',
    supplierName: 'نوفارتس فارما',
    orderDate: '٢٠٢٦/٠٤/١٣',
    expectedDate: '٢٠٢٦/٠٤/١٧',
    status: 'قيد الانتظار',
    totalItems: 15,
    receivedItems: 0,
    totalValue: 97_400,
  },
  {
    poNumber: 'PO-2026-0138',
    supplierName: 'مؤسسة الدواء الوطنية',
    orderDate: '٢٠٢٦/٠٤/٠٥',
    expectedDate: '٢٠٢٦/٠٤/٠٩',
    status: 'متأخر',
    totalItems: 12,
    receivedItems: 0,
    totalValue: 64_800,
  },
  {
    poNumber: 'PO-2026-0146',
    supplierName: 'فايزر مصر',
    orderDate: '٢٠٢٦/٠٤/١٤',
    expectedDate: '٢٠٢٦/٠٤/١٩',
    status: 'مسودة',
    totalItems: 9,
    receivedItems: 0,
    totalValue: 88_000,
  },
];

// =====================================================================
// Small presentational helpers
// =====================================================================

function Section({
  title,
  subtitle,
  icon: Icon,
  iconBg = 'bg-blue-100',
  iconColor = 'text-blue-600',
  right,
  children,
}: {
  title: string;
  subtitle?: string;
  icon: React.ComponentType<{ className?: string }>;
  iconBg?: string;
  iconColor?: string;
  right?: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <section className="bg-white rounded-2xl shadow-lg overflow-hidden">
      <header className="flex items-center justify-between gap-4 p-6 border-b border-gray-100">
        <div className="flex items-center gap-3">
          <div className={`p-3 rounded-xl ${iconBg}`}>
            <Icon className={`w-6 h-6 ${iconColor}`} />
          </div>
          <div>
            <h2 className="text-gray-900 font-semibold">{title}</h2>
            {subtitle && (
              <p className="text-sm text-gray-500">{subtitle}</p>
            )}
          </div>
        </div>
        {right && <div className="flex-shrink-0">{right}</div>}
      </header>
      <div className="p-6">{children}</div>
    </section>
  );
}

function KPICard({
  label,
  value,
  sub,
  icon: Icon,
  iconBg,
  iconColor,
}: {
  label: string;
  value: string;
  sub?: string;
  icon: React.ComponentType<{ className?: string }>;
  iconBg: string;
  iconColor: string;
}) {
  return (
    <div className="bg-white rounded-2xl p-6 shadow-lg">
      <div className="flex items-center gap-3 mb-2">
        <div className={`p-3 rounded-xl ${iconBg}`}>
          <Icon className={`w-6 h-6 ${iconColor}`} />
        </div>
        <div>
          <div className="text-sm text-gray-600">{label}</div>
          <div className="text-2xl font-bold text-gray-900">{value}</div>
        </div>
      </div>
      {sub && <div className="text-xs text-gray-500">{sub}</div>}
    </div>
  );
}

function ProgressBar({
  value,
  colorClass,
}: {
  value: number;
  colorClass: string;
}) {
  return (
    <div className="flex items-center gap-2">
      <div className="flex-1 max-w-[80px] h-2 bg-gray-200 rounded-full overflow-hidden">
        <div
          className={`h-full rounded-full ${colorClass}`}
          style={{ width: `${Math.min(Math.max(value, 0), 100)}%` }}
        />
      </div>
      <span className="text-sm font-medium text-gray-900 min-w-[40px] text-left">
        {value}%
      </span>
    </div>
  );
}

function StatusBadge({ status }: { status: PipelineRow['status'] }) {
  const styles: Record<PipelineRow['status'], string> = {
    'تم الاستلام': 'bg-green-100 text-green-800',
    'تم الاستلام جزئياً': 'bg-blue-100 text-blue-800',
    مؤكد: 'bg-indigo-100 text-indigo-800',
    'قيد الانتظار': 'bg-yellow-100 text-yellow-800',
    مسودة: 'bg-gray-100 text-gray-700',
    متأخر: 'bg-red-100 text-red-800',
    ملغي: 'bg-red-50 text-red-600 line-through',
  };
  return (
    <span className={`inline-flex px-3 py-1 rounded-full text-xs font-medium ${styles[status]}`}>
      {status}
    </span>
  );
}

function TrendChip({
  trend,
  changePct,
}: {
  trend: CategorySpendRow['trend'];
  changePct: number;
}) {
  if (trend === 'up') {
    return (
      <span className="inline-flex items-center gap-1 text-xs font-medium text-green-700 bg-green-50 px-2 py-1 rounded-full">
        <TrendingUp className="w-3 h-3" />+{changePct.toFixed(1)}%
      </span>
    );
  }
  if (trend === 'down') {
    return (
      <span className="inline-flex items-center gap-1 text-xs font-medium text-red-700 bg-red-50 px-2 py-1 rounded-full">
        <TrendingDown className="w-3 h-3" />
        {changePct.toFixed(1)}%
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 text-xs font-medium text-gray-600 bg-gray-100 px-2 py-1 rounded-full">
      {changePct >= 0 ? '+' : ''}
      {changePct.toFixed(1)}%
    </span>
  );
}

// =====================================================================
// Main page
// =====================================================================

export function SupplyChainReports() {
  const [selectedPeriod, setSelectedPeriod] = useState<'week' | 'month' | 'quarter' | 'year'>('month');
  const [selectedCategory, setSelectedCategory] = useState<string>('all');

  // ---- Supplier Performance derived KPIs ----
  const supplierKpis = useMemo(() => {
    const rows = MOCK_SUPPLIER_PERFORMANCE;
    const avg = (key: keyof SupplierPerformanceRow) =>
      rows.reduce((acc, r) => acc + (r[key] as number), 0) / rows.length;
    return {
      suppliersCount: rows.length,
      avgLeadTime: avg('avgLeadTimeDays'),
      avgOnTime: avg('onTimeRate'),
      avgFulfillment: avg('fulfillmentRate'),
      avgQuality: avg('qualityAcceptance'),
      bestSupplier: [...rows].sort((a, b) => b.reliabilityScore - a.reliabilityScore)[0],
      atRisk: rows.filter((r) => r.rating === 'يحتاج مراجعة').length,
    };
  }, []);

  const radarData = useMemo(
    () =>
      MOCK_SUPPLIER_PERFORMANCE.slice(0, 5).map((s) => ({
        supplier: s.supplierName.split(' ')[0],
        'التسليم في الموعد': s.onTimeRate,
        'تنفيذ الكميات': s.fulfillmentRate,
        الجودة: s.qualityAcceptance,
      })),
    []
  );

  // ---- Pipeline derived values ----
  const pipelineChartData = useMemo(
    () => [
      { name: 'مسودة', value: MOCK_PIPELINE_SUMMARY.draft, color: '#9ca3af' },
      { name: 'قيد الانتظار', value: MOCK_PIPELINE_SUMMARY.pending, color: '#f59e0b' },
      { name: 'مؤكد', value: MOCK_PIPELINE_SUMMARY.confirmed, color: '#6366f1' },
      { name: 'استلام جزئي', value: MOCK_PIPELINE_SUMMARY.partiallyReceived, color: '#3b82f6' },
      { name: 'تم الاستلام', value: MOCK_PIPELINE_SUMMARY.fullyReceived, color: '#10b981' },
      { name: 'متأخر', value: MOCK_PIPELINE_SUMMARY.overdue, color: '#ef4444' },
    ],
    []
  );

  const receivedRate =
    (MOCK_PIPELINE_SUMMARY.receivedValue / MOCK_PIPELINE_SUMMARY.totalValue) * 100;

  // ---- Price variance filtered ----
  const filteredVariance = useMemo(() => {
    if (selectedCategory === 'all') return MOCK_PRICE_VARIANCE;
    return MOCK_PRICE_VARIANCE.filter((r) => r.category === selectedCategory);
  }, [selectedCategory]);

  const uniqueVarianceCategories = useMemo(
    () => Array.from(new Set(MOCK_PRICE_VARIANCE.map((r) => r.category))),
    []
  );

  return (
    <div className="space-y-6" dir="rtl">
      {/* ====================== Page header ====================== */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 mb-1">تقارير المشتريات</h1>
          <p className="text-gray-600">
            لوحات متابعة مفصلة لأداء الموردين، تباين الأسعار، فئات الشراء، وخط أنابيب الطلبات
          </p>
        </div>
        <button className="flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors shadow-lg">
          <Download className="w-5 h-5" />
          <span>تصدير التقرير الكامل</span>
        </button>
      </div>

      {/* ====================== Filters bar ====================== */}
      <div className="bg-white rounded-xl p-4 shadow-lg">
        <div className="flex flex-col md:flex-row gap-4">
          <div className="flex-1">
            <label className="block text-sm font-medium text-gray-700 mb-2">
              الفترة الزمنية
            </label>
            <select
              value={selectedPeriod}
              onChange={(e) => setSelectedPeriod(e.target.value as typeof selectedPeriod)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="week">آخر أسبوع</option>
              <option value="month">آخر شهر</option>
              <option value="quarter">آخر ربع سنة</option>
              <option value="year">آخر سنة</option>
            </select>
          </div>
          <div className="flex-1">
            <label className="block text-sm font-medium text-gray-700 mb-2">
              فئة الأدوية (لتقرير تباين الأسعار)
            </label>
            <select
              value={selectedCategory}
              onChange={(e) => setSelectedCategory(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="all">جميع الفئات</option>
              {uniqueVarianceCategories.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>
          <div className="flex items-end">
            <button className="w-full px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors flex items-center justify-center gap-2">
              <Filter className="w-5 h-5" />
              <span>تطبيق الفلاتر</span>
            </button>
          </div>
        </div>
      </div>

      {/* ====================== Headline KPIs ====================== */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        <KPICard
          label="عدد الموردين النشطين"
          value={`${supplierKpis.suppliersCount}`}
          sub={`أعلى تقييم: ${supplierKpis.bestSupplier.supplierName}`}
          icon={Truck}
          iconBg="bg-blue-100"
          iconColor="text-blue-600"
        />
        <KPICard
          label="متوسط وقت التسليم"
          value={`${supplierKpis.avgLeadTime.toFixed(1)} يوم`}
          sub={`التسليم في الموعد: ${supplierKpis.avgOnTime.toFixed(0)}%`}
          icon={Clock}
          iconBg="bg-purple-100"
          iconColor="text-purple-600"
        />
        <KPICard
          label="القيمة الإجمالية للمشتريات"
          value={`${(MOCK_PIPELINE_SUMMARY.totalValue / 1_000_000).toFixed(2)}M ج.م`}
          sub={`مُستلم: ${(MOCK_PIPELINE_SUMMARY.receivedValue / 1_000_000).toFixed(2)}M (${receivedRate.toFixed(0)}%)`}
          icon={DollarSign}
          iconBg="bg-green-100"
          iconColor="text-green-600"
        />
        <KPICard
          label="طلبات متأخرة تستدعي الانتباه"
          value={`${MOCK_PIPELINE_SUMMARY.overdue}`}
          sub={`موردون يحتاجون مراجعة: ${supplierKpis.atRisk}`}
          icon={AlertTriangle}
          iconBg="bg-red-100"
          iconColor="text-red-600"
        />
      </div>

      {/* ====================== 1) Supplier Performance ====================== */}
      <Section
        title="أداء الموردين"
        subtitle="مقاييس زمن التسليم، نسبة تنفيذ الطلبات، وموثوقية الموزعين الدوائيين"
        icon={ShieldCheck}
        iconBg="bg-blue-100"
        iconColor="text-blue-600"
        right={
          <div className="flex items-center gap-2 text-sm text-gray-600">
            <Star className="w-4 h-4 text-yellow-500" />
            <span>متوسط تقييم الموثوقية: {(supplierKpis.avgFulfillment / 20).toFixed(1)}/5</span>
          </div>
        }
      >
        <div className="grid grid-cols-1 lg:grid-cols-5 gap-6 mb-6">
          <div className="lg:col-span-3 bg-gray-50 rounded-xl p-4 border border-gray-100">
            <h3 className="text-sm font-medium text-gray-700 mb-3">
              مقارنة متعددة الأبعاد لأفضل ٥ موردين
            </h3>
            <ResponsiveContainer width="100%" height={300}>
              <RadarChart data={radarData} outerRadius={100}>
                <PolarGrid stroke="#e5e7eb" />
                <PolarAngleAxis dataKey="supplier" stroke="#6b7280" />
                <PolarRadiusAxis angle={90} domain={[0, 100]} stroke="#9ca3af" />
                <Radar
                  name="التسليم في الموعد"
                  dataKey="التسليم في الموعد"
                  stroke="#3b82f6"
                  fill="#3b82f6"
                  fillOpacity={0.25}
                />
                <Radar
                  name="تنفيذ الكميات"
                  dataKey="تنفيذ الكميات"
                  stroke="#10b981"
                  fill="#10b981"
                  fillOpacity={0.25}
                />
                <Radar
                  name="الجودة"
                  dataKey="الجودة"
                  stroke="#8b5cf6"
                  fill="#8b5cf6"
                  fillOpacity={0.25}
                />
                <Legend />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#fff',
                    border: '1px solid #e5e7eb',
                    borderRadius: '8px',
                    direction: 'rtl',
                  }}
                />
              </RadarChart>
            </ResponsiveContainer>
          </div>

          <div className="lg:col-span-2 grid grid-cols-1 gap-3 content-start">
            <div className="rounded-xl p-4 border border-blue-100 bg-blue-50">
              <div className="text-xs text-blue-700 mb-1">متوسط نسبة تنفيذ الطلبات</div>
              <div className="text-3xl font-bold text-blue-900">
                {supplierKpis.avgFulfillment.toFixed(0)}%
              </div>
              <p className="text-xs text-blue-700 mt-1">
                مقياس: الكمية المستلمة ÷ الكمية المطلوبة
              </p>
            </div>
            <div className="rounded-xl p-4 border border-purple-100 bg-purple-50">
              <div className="text-xs text-purple-700 mb-1">متوسط نسبة التسليم في الموعد</div>
              <div className="text-3xl font-bold text-purple-900">
                {supplierKpis.avgOnTime.toFixed(0)}%
              </div>
              <p className="text-xs text-purple-700 mt-1">
                مقياس: التسليمات في تاريخها ÷ إجمالي التسليمات
              </p>
            </div>
            <div className="rounded-xl p-4 border border-green-100 bg-green-50">
              <div className="text-xs text-green-700 mb-1">متوسط نسبة القبول (الجودة)</div>
              <div className="text-3xl font-bold text-green-900">
                {supplierKpis.avgQuality.toFixed(0)}%
              </div>
              <p className="text-xs text-green-700 mt-1">
                مقياس: الدفعات المقبولة ÷ الدفعات المستلمة
              </p>
            </div>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">المورد</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">عدد الأوامر</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">زمن التسليم</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  التسليم في الموعد
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  نسبة التنفيذ
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الجودة</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الموثوقية</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">التصنيف</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {MOCK_SUPPLIER_PERFORMANCE.map((s) => (
                <tr key={s.supplierId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 font-medium text-gray-900">
                    {s.supplierName}
                    <div className="text-xs text-gray-500">{s.supplierId}</div>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{s.totalOrders}</td>
                  <td className="px-6 py-4 text-gray-600">{s.avgLeadTimeDays.toFixed(1)} يوم</td>
                  <td className="px-6 py-4">
                    <ProgressBar
                      value={s.onTimeRate}
                      colorClass={
                        s.onTimeRate >= 90
                          ? 'bg-green-500'
                          : s.onTimeRate >= 80
                          ? 'bg-blue-500'
                          : 'bg-yellow-500'
                      }
                    />
                  </td>
                  <td className="px-6 py-4">
                    <ProgressBar
                      value={s.fulfillmentRate}
                      colorClass={
                        s.fulfillmentRate >= 95
                          ? 'bg-green-500'
                          : s.fulfillmentRate >= 85
                          ? 'bg-blue-500'
                          : 'bg-yellow-500'
                      }
                    />
                  </td>
                  <td className="px-6 py-4">
                    <ProgressBar
                      value={s.qualityAcceptance}
                      colorClass={
                        s.qualityAcceptance >= 95
                          ? 'bg-green-500'
                          : s.qualityAcceptance >= 85
                          ? 'bg-blue-500'
                          : 'bg-yellow-500'
                      }
                    />
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-1 text-yellow-500">
                      {Array.from({ length: 5 }).map((_, i) => (
                        <Star
                          key={i}
                          className={`w-4 h-4 ${
                            i < Math.round(s.reliabilityScore)
                              ? 'fill-yellow-400 text-yellow-400'
                              : 'text-gray-300'
                          }`}
                        />
                      ))}
                      <span className="text-sm text-gray-700 mr-1">
                        {s.reliabilityScore.toFixed(1)}
                      </span>
                    </div>
                  </td>
                  <td className="px-6 py-4">
                    <span
                      className={`inline-flex px-3 py-1 rounded-full text-xs font-medium ${
                        s.rating === 'ممتاز'
                          ? 'bg-green-100 text-green-800'
                          : s.rating === 'جيد جداً'
                          ? 'bg-blue-100 text-blue-800'
                          : s.rating === 'جيد'
                          ? 'bg-yellow-100 text-yellow-800'
                          : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {s.rating}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      {/* ====================== 2) Purchase Price Variance ====================== */}
      <Section
        title="تباين أسعار الشراء"
        subtitle="تتبع تغيرات تكلفة الأدوية الأكثر تداولاً عبر الأشهر"
        icon={BarChart3}
        iconBg="bg-indigo-100"
        iconColor="text-indigo-600"
      >
        <div className="bg-gray-50 rounded-xl p-4 border border-gray-100 mb-6">
          <h3 className="text-sm font-medium text-gray-700 mb-3">
            اتجاه الأسعار الشهري — {selectedCategory === 'all' ? 'جميع الفئات' : selectedCategory}
          </h3>
          <ResponsiveContainer width="100%" height={320}>
            <LineChart
              data={MOCK_PRICE_VARIANCE[0].history.map((_, idx) => {
                const base: Record<string, number | string> = {
                  month: MOCK_PRICE_VARIANCE[0].history[idx].month,
                };
                filteredVariance.forEach((row) => {
                  base[row.productName] = row.history[idx].price;
                });
                return base;
              })}
            >
              <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
              <XAxis dataKey="month" stroke="#6b7280" />
              <YAxis stroke="#6b7280" />
              <Tooltip
                contentStyle={{
                  backgroundColor: '#fff',
                  border: '1px solid #e5e7eb',
                  borderRadius: '8px',
                  direction: 'rtl',
                }}
                formatter={(v: number) => `${v.toLocaleString()} ج.م`}
              />
              <Legend />
              {filteredVariance.map((row, idx) => (
                <Line
                  key={row.productId}
                  type="monotone"
                  dataKey={row.productName}
                  stroke={
                    ['#3b82f6', '#10b981', '#8b5cf6', '#f59e0b', '#ec4899'][idx % 5]
                  }
                  strokeWidth={2}
                  dot={{ r: 3 }}
                />
              ))}
            </LineChart>
          </ResponsiveContainer>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الدواء</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الفئة</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">السعر الحالي</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  متوسط السعر
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  نسبة التباين
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  اتجاه آخر ٦ أشهر
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filteredVariance.map((row) => (
                <tr key={row.productId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 font-medium text-gray-900">
                    {row.productName}
                    <div className="text-xs text-gray-500">{row.productId}</div>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{row.category}</td>
                  <td className="px-6 py-4 text-gray-900 font-semibold">
                    {row.currentPrice.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4 text-gray-600">
                    {row.avgPrice.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4">
                    <span
                      className={`inline-flex items-center gap-1 px-3 py-1 rounded-full text-xs font-medium ${
                        row.variancePct > 5
                          ? 'bg-red-100 text-red-800'
                          : row.variancePct > 0
                          ? 'bg-yellow-100 text-yellow-800'
                          : 'bg-green-100 text-green-800'
                      }`}
                    >
                      {row.variancePct > 0 ? (
                        <TrendingUp className="w-3 h-3" />
                      ) : (
                        <TrendingDown className="w-3 h-3" />
                      )}
                      {row.variancePct > 0 ? '+' : ''}
                      {row.variancePct.toFixed(1)}%
                    </span>
                  </td>
                  <td className="px-6 py-4" style={{ minWidth: 140 }}>
                    <ResponsiveContainer width="100%" height={40}>
                      <LineChart data={row.history}>
                        <Line
                          type="monotone"
                          dataKey="price"
                          stroke={row.variancePct > 0 ? '#ef4444' : '#10b981'}
                          strokeWidth={2}
                          dot={false}
                        />
                      </LineChart>
                    </ResponsiveContainer>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      {/* ====================== 3) Top Purchased Categories ====================== */}
      <Section
        title="أفضل فئات الشراء"
        subtitle="توزيع الإنفاق على الفئات الدوائية المختلفة"
        icon={Package}
        iconBg="bg-emerald-100"
        iconColor="text-emerald-600"
      >
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
          <div className="bg-gray-50 rounded-xl p-4 border border-gray-100">
            <h3 className="text-sm font-medium text-gray-700 mb-3">حصة كل فئة من الإنفاق</h3>
            <ResponsiveContainer width="100%" height={280}>
              <PieChart>
                <Pie
                  data={MOCK_CATEGORY_SPEND}
                  dataKey="spend"
                  nameKey="category"
                  cx="50%"
                  cy="50%"
                  innerRadius={50}
                  outerRadius={90}
                  paddingAngle={2}
                >
                  {MOCK_CATEGORY_SPEND.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#fff',
                    border: '1px solid #e5e7eb',
                    borderRadius: '8px',
                    direction: 'rtl',
                  }}
                  formatter={(v: number) => `${v.toLocaleString()} ج.م`}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>

          <div className="lg:col-span-2 bg-gray-50 rounded-xl p-4 border border-gray-100">
            <h3 className="text-sm font-medium text-gray-700 mb-3">
              الإنفاق بالجنيه المصري لكل فئة
            </h3>
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={MOCK_CATEGORY_SPEND} layout="vertical" margin={{ left: 20 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis type="number" stroke="#6b7280" />
                <YAxis
                  type="category"
                  dataKey="category"
                  stroke="#6b7280"
                  width={180}
                  tick={{ fontSize: 12 }}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#fff',
                    border: '1px solid #e5e7eb',
                    borderRadius: '8px',
                    direction: 'rtl',
                  }}
                  formatter={(v: number) => `${v.toLocaleString()} ج.م`}
                />
                <Bar dataKey="spend" radius={[0, 8, 8, 0]}>
                  {MOCK_CATEGORY_SPEND.map((entry, index) => (
                    <Cell key={`bar-${index}`} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الفئة</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  إجمالي الإنفاق
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  عدد الطلبات
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  الحصة من الإجمالي
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  التغير عن الفترة السابقة
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {MOCK_CATEGORY_SPEND.map((row) => (
                <tr key={row.category} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <span
                        className="w-3 h-3 rounded-full"
                        style={{ backgroundColor: row.color }}
                      />
                      <span className="font-medium text-gray-900">{row.category}</span>
                    </div>
                  </td>
                  <td className="px-6 py-4 font-semibold text-gray-900">
                    {row.spend.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4 text-gray-600">{row.ordersCount}</td>
                  <td className="px-6 py-4">
                    <ProgressBar value={row.sharePct} colorClass="bg-blue-500" />
                  </td>
                  <td className="px-6 py-4">
                    <TrendChip trend={row.trend} changePct={row.changePct} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      {/* ====================== 4) Pending vs Received Orders ====================== */}
      <Section
        title="الطلبات قيد التنفيذ مقابل المستلمة"
        subtitle="ملخص سريع لخط أنابيب المشتريات الحالي"
        icon={PackageCheck}
        iconBg="bg-amber-100"
        iconColor="text-amber-600"
        right={
          <div className="text-sm text-gray-600">
            نسبة الاستلام:{' '}
            <span className="font-semibold text-gray-900">{receivedRate.toFixed(0)}%</span>
          </div>
        }
      >
        {/* Status mini-KPIs */}
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3 mb-6">
          <KPICard
            label="مسودة"
            value={`${MOCK_PIPELINE_SUMMARY.draft}`}
            icon={FileText}
            iconBg="bg-gray-100"
            iconColor="text-gray-600"
          />
          <KPICard
            label="قيد الانتظار"
            value={`${MOCK_PIPELINE_SUMMARY.pending}`}
            icon={Clock}
            iconBg="bg-yellow-100"
            iconColor="text-yellow-600"
          />
          <KPICard
            label="مؤكدة"
            value={`${MOCK_PIPELINE_SUMMARY.confirmed}`}
            icon={CheckCircle}
            iconBg="bg-indigo-100"
            iconColor="text-indigo-600"
          />
          <KPICard
            label="استلام جزئي"
            value={`${MOCK_PIPELINE_SUMMARY.partiallyReceived}`}
            icon={Package}
            iconBg="bg-blue-100"
            iconColor="text-blue-600"
          />
          <KPICard
            label="تم الاستلام"
            value={`${MOCK_PIPELINE_SUMMARY.fullyReceived}`}
            icon={PackageCheck}
            iconBg="bg-green-100"
            iconColor="text-green-600"
          />
          <KPICard
            label="متأخرة"
            value={`${MOCK_PIPELINE_SUMMARY.overdue}`}
            icon={PackageX}
            iconBg="bg-red-100"
            iconColor="text-red-600"
          />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
          <div className="lg:col-span-2 bg-gray-50 rounded-xl p-4 border border-gray-100">
            <h3 className="text-sm font-medium text-gray-700 mb-3">
              توزيع حالات الطلبات الحالية
            </h3>
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={pipelineChartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis dataKey="name" stroke="#6b7280" />
                <YAxis stroke="#6b7280" />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#fff',
                    border: '1px solid #e5e7eb',
                    borderRadius: '8px',
                    direction: 'rtl',
                  }}
                />
                <Bar dataKey="value" radius={[8, 8, 0, 0]}>
                  {pipelineChartData.map((entry, index) => (
                    <Cell key={`pipe-${index}`} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>

          <div className="bg-gradient-to-br from-blue-50 to-indigo-50 rounded-xl p-5 border border-blue-100">
            <h3 className="text-sm font-medium text-blue-900 mb-2">نسبة الاستلام الإجمالية</h3>
            <div className="text-4xl font-bold text-blue-900 mb-2">
              {receivedRate.toFixed(1)}%
            </div>
            <p className="text-xs text-blue-700 mb-4">
              {MOCK_PIPELINE_SUMMARY.receivedValue.toLocaleString()} ج.م من أصل{' '}
              {MOCK_PIPELINE_SUMMARY.totalValue.toLocaleString()} ج.م
            </p>
            <div className="h-3 bg-white rounded-full overflow-hidden border border-blue-100">
              <div
                className="h-full bg-gradient-to-r from-blue-500 to-indigo-500 rounded-full"
                style={{ width: `${receivedRate}%` }}
              />
            </div>
            <div className="mt-4 grid grid-cols-2 gap-2 text-xs text-blue-800">
              <div className="bg-white/70 rounded-lg p-2">
                <div className="text-[11px] text-blue-700">قيد التنفيذ</div>
                <div className="font-bold">
                  {MOCK_PIPELINE_SUMMARY.draft +
                    MOCK_PIPELINE_SUMMARY.pending +
                    MOCK_PIPELINE_SUMMARY.confirmed +
                    MOCK_PIPELINE_SUMMARY.partiallyReceived}
                </div>
              </div>
              <div className="bg-white/70 rounded-lg p-2">
                <div className="text-[11px] text-blue-700">منتهية</div>
                <div className="font-bold">
                  {MOCK_PIPELINE_SUMMARY.fullyReceived + MOCK_PIPELINE_SUMMARY.cancelled}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">رقم الطلب</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">المورد</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">تاريخ الطلب</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">
                  التاريخ المتوقع
                </th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الأصناف</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">القيمة</th>
                <th className="px-6 py-3 text-right text-gray-700 font-medium">الحالة</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {MOCK_PIPELINE_ROWS.map((row) => (
                <tr key={row.poNumber} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 font-medium text-gray-900">{row.poNumber}</td>
                  <td className="px-6 py-4 text-gray-700">{row.supplierName}</td>
                  <td className="px-6 py-4 text-gray-600">{row.orderDate}</td>
                  <td className="px-6 py-4 text-gray-600">{row.expectedDate}</td>
                  <td className="px-6 py-4 text-gray-600">
                    {row.receivedItems}/{row.totalItems}
                  </td>
                  <td className="px-6 py-4 font-medium text-green-700">
                    {row.totalValue.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4">
                    <StatusBadge status={row.status} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      {/* ====================== Export options ====================== */}
      <div className="bg-gradient-to-r from-blue-50 to-purple-50 rounded-xl p-6 border border-blue-200">
        <h3 className="text-gray-900 font-semibold mb-4">خيارات التصدير</h3>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <FileText className="w-5 h-5 text-blue-600" />
            <span className="text-gray-900">تقرير PDF مفصل</span>
          </button>
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <Download className="w-5 h-5 text-green-600" />
            <span className="text-gray-900">جدول Excel</span>
          </button>
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <TrendingUp className="w-5 h-5 text-purple-600" />
            <span className="text-gray-900">تقرير تحليلي</span>
          </button>
        </div>
      </div>
    </div>
  );
}
