import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronLeft,
  Sparkles,
  PackageSearch,
  Calendar,
  Archive,
  ShieldCheck,
  Loader2,
  AlertCircle,
  TrendingUp,
  ShoppingCart,
  FlaskConical,
  RefreshCcw,
  Search,
  X,
  Check,
} from 'lucide-react';
import {
  useRunForecast,
  useForecastProducts,
} from '../lib/query/demand-forecast';
import { useProducts } from '../lib/query/products';
import {
  FORECAST_USE_MOCK_ENV,
  type ForecastRequest,
  type ForecastResponse,
} from '../lib/api/demand-forecast';
import type { Product } from '../lib/api/types';

/**
 * DemandForecast
 * ──────────────
 * Inventory page that collects the four parameters Chronos-2 expects,
 * sends them to `POST /api/inventory/forecast`, and displays the per-week
 * forecast + recommended order quantity in an Arabic RTL UI.
 *
 * A "mock data" toggle is available so designers / QA can exercise the page
 * without a running backend.
 */
export function DemandForecast() {
  // ── Form state — shape matches the exact API payload (snake_case keys) ────
  // `product_code` starts empty: the user picks a product by **Arabic name**
  // from the combobox below and we resolve the matching code automatically.
  const [form, setForm] = useState<ForecastRequest>({
    product_code: '',
    weeks_ahead: 4,
    current_stock: 10,
    safety_stock_weeks: 1,
  });

  // UI-only toggle — lets the user force mock responses at click-time.
  // Defaults to whatever the build-time env var says.
  const [useMock, setUseMock] = useState<boolean>(FORECAST_USE_MOCK_ENV);

  // ── Products dropdown source: the ERP `product` table ──────────────────────
  // The dropdown is populated from `GET /api/products` (paginated). We request
  // a large page because this is a picker, not a paged list view.
  // Large page size so the dropdown can show the whole catalog; backend
  // accepts `size`/`sort`, but we also pass `pageSize` for the TS interface.
  const productsQuery = useProducts({
    page: 0,
    pageSize: 1000,
    size: 1000,
    sort: 'name,asc',
  } as any);
  const productsPage = productsQuery.data;
  const erpProducts: Product[] = useMemo(
    () => productsPage?.content ?? [],
    [productsPage],
  );

  // ── Model catalog (background) ─────────────────────────────────────────────
  // Fetch the AI model's product list too so we can mark products whose
  // `sku` isn't in the trained catalog with a small "غير مدعوم" badge.
  // This never blocks selection — the user can still pick any ERP product.
  const { data: modelProducts = [] } = useForecastProducts(useMock);
  const modelCodes = useMemo(
    () => new Set(modelProducts.map((p) => p.product_code)),
    [modelProducts],
  );

  const isLoadingProducts = productsQuery.isLoading;
  const productsError = productsQuery.error as any;

  const forecastMutation = useRunForecast();
  const result: ForecastResponse | undefined = forecastMutation.data;
  const isLoading = forecastMutation.isPending;
  const error = forecastMutation.error as any;

  // ── Handlers ──────────────────────────────────────────────────────────────
  const handleChange = <K extends keyof ForecastRequest>(
    key: K,
    value: ForecastRequest[K],
  ) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    // Normalise numeric fields (inputs always produce strings).
    const payload: ForecastRequest = {
      product_code: String(form.product_code).trim(),
      weeks_ahead: Number(form.weeks_ahead) || 4,
      current_stock: Number(form.current_stock) || 0,
      safety_stock_weeks: Number(form.safety_stock_weeks) || 0,
    };
    forecastMutation.mutate({ request: payload, useMock });
  };

  const handleReset = () => {
    forecastMutation.reset();
    setForm({
      product_code: '',
      weeks_ahead: 4,
      current_stock: 0,
      safety_stock_weeks: 1,
    });
  };

  const errorMessage =
    error?.message || 'تعذّر الاتصال بخدمة التنبؤ. يرجى المحاولة مرة أخرى.';

  return (
    <div className="p-6 space-y-6" dir="rtl">
      {/* ── Breadcrumb ─────────────────────────────────────────────────── */}
      <div className="flex items-center gap-2 text-sm text-gray-600">
        <span>الرئيسية</span>
        <ChevronLeft className="w-4 h-4" />
        <span>إدارة المخزون</span>
        <ChevronLeft className="w-4 h-4" />
        <span className="text-gray-900">التنبؤ الذكي بالطلب</span>
      </div>

      {/* ── Page header ───────────────────────────────────────────────── */}
      <div className="flex items-center justify-between">
        <div>
          <div className="flex items-center gap-3 mb-1">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-indigo-500 to-purple-600 flex items-center justify-center text-white">
              <Sparkles className="w-5 h-5" />
            </div>
            <h1 className="text-2xl">التنبؤ الذكي بالطلب</h1>
          </div>
          <p className="text-gray-600 pr-13">
            احصل على توقعات أسبوعية للطلب وكمية الشراء الموصى بها، مدعومة بنموذج
            الذكاء الاصطناعي Chronos-2.
          </p>
        </div>

        {/* Mock-mode toggle */}
        <label className="flex items-center gap-3 bg-white border border-gray-200 rounded-xl px-4 py-2.5 cursor-pointer hover:border-indigo-300 transition-colors">
          <FlaskConical
            className={`w-5 h-5 ${useMock ? 'text-indigo-600' : 'text-gray-400'}`}
          />
          <div className="text-right">
            <div className="text-sm font-medium text-gray-900">
              بيانات تجريبية
            </div>
            <div className="text-xs text-gray-500">للتجربة بدون الاتصال بالخادم</div>
          </div>
          <input
            type="checkbox"
            checked={useMock}
            onChange={(e) => setUseMock(e.target.checked)}
            className="w-5 h-5 accent-indigo-600"
          />
        </label>
      </div>

      {/* ── Forecast input form ───────────────────────────────────────── */}
      <form
        onSubmit={handleSubmit}
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
      >
        <h2 className="text-lg font-medium mb-4 text-gray-900">
          معايير التنبؤ
        </h2>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          {/* Product picker — search by Arabic name, submit the code */}
          <div className="lg:col-span-1">
            <label className="block text-sm text-gray-700 mb-2">
              <PackageSearch className="w-4 h-4 inline ml-1 text-indigo-500" />
              المنتج
            </label>
            <ProductCombobox
              products={erpProducts}
              modelCodes={modelCodes}
              isLoading={isLoadingProducts}
              loadError={productsError?.message}
              selectedCode={form.product_code}
              onSelect={(p) => handleChange('product_code', p.sku ?? '')}
              onClear={() => handleChange('product_code', '')}
            />
          </div>

          {/* weeks_ahead */}
          <div>
            <label className="block text-sm text-gray-700 mb-2">
              <Calendar className="w-4 h-4 inline ml-1 text-indigo-500" />
              عدد الأسابيع (1 - 26)
            </label>
            <input
              type="number"
              required
              min={1}
              max={26}
              value={form.weeks_ahead}
              onChange={(e) =>
                handleChange('weeks_ahead', Number(e.target.value))
              }
              className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 text-right"
            />
          </div>

          {/* current_stock */}
          <div>
            <label className="block text-sm text-gray-700 mb-2">
              <Archive className="w-4 h-4 inline ml-1 text-indigo-500" />
              المخزون الحالي
            </label>
            <input
              type="number"
              required
              min={0}
              step="any"
              value={form.current_stock}
              onChange={(e) =>
                handleChange('current_stock', Number(e.target.value))
              }
              className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 text-right"
            />
          </div>

          {/* safety_stock_weeks */}
          <div>
            <label className="block text-sm text-gray-700 mb-2">
              <ShieldCheck className="w-4 h-4 inline ml-1 text-indigo-500" />
              أسابيع المخزون الآمن
            </label>
            <input
              type="number"
              required
              min={0}
              max={8}
              step="any"
              value={form.safety_stock_weeks}
              onChange={(e) =>
                handleChange('safety_stock_weeks', Number(e.target.value))
              }
              className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 text-right"
            />
          </div>
        </div>

        {/* Actions */}
        <div className="flex items-center gap-3 mt-6">
          <button
            type="submit"
            disabled={isLoading || !form.product_code.trim()}
            className="inline-flex items-center gap-2 px-6 py-2.5 bg-gradient-to-br from-indigo-500 to-purple-600 text-white rounded-lg hover:opacity-95 disabled:opacity-50 disabled:cursor-not-allowed transition-opacity"
          >
            {isLoading ? (
              <>
                <Loader2 className="w-5 h-5 animate-spin" />
                جارٍ تشغيل النموذج...
              </>
            ) : (
              <>
                <Sparkles className="w-5 h-5" />
                تشغيل التنبؤ
              </>
            )}
          </button>

          <button
            type="button"
            onClick={handleReset}
            disabled={isLoading}
            className="inline-flex items-center gap-2 px-6 py-2.5 border border-gray-200 rounded-lg text-gray-700 hover:bg-gray-50 transition-colors"
          >
            <RefreshCcw className="w-4 h-4" />
            إعادة تعيين
          </button>

          {useMock && (
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-indigo-50 text-indigo-700 text-xs">
              <FlaskConical className="w-3.5 h-3.5" />
              وضع البيانات التجريبية مُفعَّل
            </span>
          )}
        </div>
      </form>

      {/* ── Loading skeleton ─────────────────────────────────────────── */}
      {isLoading && <ForecastSkeleton />}

      {/* ── Error state ──────────────────────────────────────────────── */}
      {!isLoading && error && (
        <div className="bg-white rounded-2xl shadow-sm border border-red-100 p-6">
          <div className="flex items-start gap-3">
            <div className="w-10 h-10 rounded-xl bg-red-100 text-red-600 flex items-center justify-center flex-shrink-0">
              <AlertCircle className="w-5 h-5" />
            </div>
            <div className="flex-1">
              <h3 className="text-red-700 font-medium mb-1">
                حدث خطأ أثناء تشغيل التنبؤ
              </h3>
              <p className="text-sm text-gray-600">{errorMessage}</p>
              <p className="text-xs text-gray-400 mt-2">
                يمكنك تفعيل وضع البيانات التجريبية لتجربة الواجهة دون الاتصال
                بالخادم.
              </p>
            </div>
          </div>
        </div>
      )}

      {/* ── Results ──────────────────────────────────────────────────── */}
      {!isLoading && !error && result && (
        <ForecastResult
          result={result}
          productId={erpProducts.find(p => p.sku === result.product_code)?.id}
        />
      )}

      {/* ── Empty placeholder ─────────────────────────────────────────── */}
      {!isLoading && !error && !result && (
        <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-12 text-center text-gray-500">
          <Sparkles className="w-16 h-16 mx-auto mb-4 text-indigo-300" />
          <p className="text-lg font-medium text-gray-700 mb-1">
            لا توجد نتائج بعد
          </p>
          <p className="text-sm">
            اختر المنتج من القائمة ثم اضغط «تشغيل التنبؤ» لعرض التوقعات.
          </p>
        </div>
      )}
    </div>
  );
}

import { demandForecastApi } from '../lib/api/demand-forecast';
import { toast } from 'sonner';

interface ForecastResultProps {
  result: ForecastResponse;
  productId?: number;
}

function ForecastResult({ result, productId }: ForecastResultProps) {
  const [isRequesting, setIsRequesting] = useState(false);
  const [isRequested, setIsRequested] = useState(false);

  const fmt = (v: number) =>
    new Intl.NumberFormat('ar-EG', {
      maximumFractionDigits: 2,
    }).format(v);

  const stats = [
    {
      label: 'إجمالي الطلب المتوقع',
      value: fmt(result.total_forecast),
      icon: TrendingUp,
      accent: 'from-indigo-500 to-blue-600',
    },
    {
      label: 'المخزون الآمن',
      value: fmt(result.safety_stock),
      icon: ShieldCheck,
      accent: 'from-emerald-500 to-teal-600',
    },
    {
      label: 'المخزون الحالي',
      value: fmt(result.current_stock),
      icon: Archive,
      accent: 'from-slate-500 to-slate-700',
    },
    {
      label: 'الكمية الموصى بشرائها',
      value: fmt(result.recommended_order),
      icon: ShoppingCart,
      accent: 'from-amber-500 to-orange-600',
    },
  ];

  const handleRequestReplenishment = async () => {
    if (!productId || result.recommended_order <= 0) return;
    try {
      setIsRequesting(true);
      // Hardcoded locationId = 1 for Main Warehouse for now
      await demandForecastApi.requestForecastReplenishment(productId, Math.ceil(result.recommended_order), 1);
      toast.success('تم إرسال طلب التوريد للمخزن بنجاح');
      setIsRequested(true);
    } catch (err: any) {
      toast.error(err.message || 'حدث خطأ أثناء إرسال الطلب');
    } finally {
      setIsRequesting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header card with product meta */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
        <div className="flex items-start justify-between flex-wrap gap-4">
          <div>
            <p className="text-sm text-gray-500 mb-1">المنتج</p>
            <h2 className="text-xl font-medium text-gray-900">
              {result.item_name || '—'}
            </h2>
            <span className="inline-block mt-2 px-3 py-1 bg-gray-100 text-gray-700 rounded-lg text-sm font-mono">
              {result.product_code}
            </span>
          </div>
          <div className="flex flex-col items-end gap-4">
            <div className="grid grid-cols-2 gap-6 text-sm text-left">
              <div>
                <p className="text-gray-500 mb-1">متوسط الطلب الأسبوعي</p>
                <p className="text-lg font-medium text-gray-900">
                  {fmt(result.avg_weekly_demand)} وحدة
                </p>
              </div>
              <div>
                <p className="text-gray-500 mb-1">عدد أسابيع التاريخ</p>
                <p className="text-lg font-medium text-gray-900">
                  {fmt(result.history_weeks)} أسبوع
                </p>
              </div>
            </div>
            {result.recommended_order > 0 && (
              <button
                onClick={handleRequestReplenishment}
                disabled={isRequesting || isRequested || !productId}
                className={`inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-all shadow-sm ${
                  isRequested
                    ? 'bg-gray-100 text-gray-500 cursor-not-allowed'
                    : 'bg-gradient-to-br from-amber-500 to-orange-600 text-white hover:opacity-95'
                }`}
              >
                {isRequesting ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : isRequested ? (
                  <Check className="w-4 h-4" />
                ) : (
                  <ShoppingCart className="w-4 h-4" />
                )}
                {isRequested ? 'تم الطلب' : 'طلب من المخزن'}
              </button>
            )}
          </div>
        </div>
      </div>

      {/* KPI grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((s, i) => (
          <div
            key={i}
            className="bg-white rounded-2xl p-6 shadow-sm border border-gray-100"
          >
            <div
              className={`w-12 h-12 rounded-xl bg-gradient-to-br ${s.accent} text-white flex items-center justify-center mb-4`}
            >
              <s.icon className="w-6 h-6" />
            </div>
            <div className="text-3xl mb-1 font-medium text-gray-900">
              {s.value}
            </div>
            <div className="text-sm text-gray-600">{s.label}</div>
          </div>
        ))}
      </div>

      {/* Weekly table */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100">
        <div className="px-6 py-4 border-b border-gray-100">
          <h3 className="text-lg font-medium text-gray-900">
            التوقعات الأسبوعية
          </h3>
          <p className="text-sm text-gray-500">
            نقطة التقدير (الوسيط) مع فترات ثقة ٨٠٪ و ٩٥٪.
          </p>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-100">
              <tr>
                <th className="text-right px-6 py-4 text-sm text-gray-600">
                  الأسبوع
                </th>
                <th className="text-right px-6 py-4 text-sm text-gray-600">
                  التوقع (الوسيط)
                </th>
                <th className="text-right px-6 py-4 text-sm text-gray-600">
                  ثقة ٨٠٪ (أدنى - أعلى)
                </th>
                <th className="text-right px-6 py-4 text-sm text-gray-600">
                  ثقة ٩٥٪ (أدنى - أعلى)
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {result.weeks_forecast.map((w) => (
                <tr key={w.week} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4">
                    <span className="inline-flex items-center justify-center w-8 h-8 rounded-lg bg-indigo-50 text-indigo-700 text-sm font-medium">
                      {w.week}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <span className="text-lg font-medium text-gray-900">
                      {fmt(w.forecast)}
                    </span>
                    <span className="text-xs text-gray-500 mr-1"> وحدة</span>
                  </td>
                  <td className="px-6 py-4 text-gray-600">
                    {fmt(w.lower_80)} - {fmt(w.upper_80)}
                  </td>
                  <td className="px-6 py-4 text-gray-600">
                    {fmt(w.lower_95)} - {fmt(w.upper_95)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Reorder formula hint */}
        <div className="px-6 py-4 bg-gray-50 border-t border-gray-100 text-xs text-gray-500">
          صيغة الطلب الموصى به: <code dir="ltr" className="font-mono text-gray-700">
            max(0, Σ forecast + safety_stock − current_stock)
          </code>
        </div>
      </div>
    </div>
  );
}

// ── Product combobox ─────────────────────────────────────────────────────────
// Populated from the ERP `product` table (`GET /api/products`).
// Shows Arabic product name; submits `product.sku` as the model's
// `product_code`. A small "غير مدعوم" badge marks products whose SKU isn't in
// the AI model's trained catalog — selection is still allowed, but the user
// knows the forecast may fail on the backend.
interface ProductComboboxProps {
  products: Product[];
  /** SKUs the AI model can forecast on. Empty = badge check disabled. */
  modelCodes: Set<string>;
  isLoading: boolean;
  loadError?: string;
  selectedCode: string;
  onSelect: (product: Product) => void;
  onClear: () => void;
}

function ProductCombobox({
  products,
  modelCodes,
  isLoading,
  loadError,
  selectedCode,
  onSelect,
  onClear,
}: ProductComboboxProps) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [highlightIdx, setHighlightIdx] = useState(0);
  const wrapperRef = useRef<HTMLDivElement | null>(null);

  // The selected SKU is authoritative; map it back to a product row for display.
  const selected = useMemo(
    () => products.find((p) => (p.sku ?? '') === selectedCode) ?? null,
    [products, selectedCode],
  );

  const supportsModelCheck = modelCodes.size > 0;
  const isSupported = (p: Product) =>
    !supportsModelCheck || (!!p.sku && modelCodes.has(p.sku));

  // Filter by Arabic name, SKU, or barcode; case-insensitive.
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    const base = q
      ? products.filter((p) => {
          return (
            p.name?.toLowerCase().includes(q) ||
            p.sku?.toLowerCase().includes(q) ||
            p.barcode?.toLowerCase().includes(q) ||
            p.scientificName?.toLowerCase().includes(q)
          );
        })
      : products;
    return base.slice(0, 100);
  }, [products, query]);

  // Close on outside click.
  useEffect(() => {
    const onDocClick = (e: MouseEvent) => {
      if (!wrapperRef.current) return;
      if (!wrapperRef.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  // Reset the keyboard highlight whenever the visible list changes.
  useEffect(() => {
    setHighlightIdx(0);
  }, [query, open]);

  const pick = (product: Product) => {
    onSelect(product);
    setQuery('');
    setOpen(false);
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setOpen(true);
      setHighlightIdx((i) => Math.min(i + 1, filtered.length - 1));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setHighlightIdx((i) => Math.max(i - 1, 0));
    } else if (e.key === 'Enter') {
      if (open && filtered[highlightIdx]) {
        e.preventDefault();
        pick(filtered[highlightIdx]);
      }
    } else if (e.key === 'Escape') {
      setOpen(false);
    }
  };

  return (
    <div className="relative" ref={wrapperRef}>
      {/* Control */}
      <div
        className={`w-full px-3 py-2 border rounded-lg bg-white flex items-center gap-2 transition-colors ${
          open
            ? 'border-indigo-400 ring-2 ring-indigo-100'
            : 'border-gray-200 hover:border-gray-300'
        }`}
      >
        <Search className="w-4 h-4 text-gray-400 flex-shrink-0" />
        <input
          type="text"
          value={open ? query : selected?.name ?? ''}
          onChange={(e) => {
            setQuery(e.target.value);
            setOpen(true);
          }}
          onFocus={() => setOpen(true)}
          onKeyDown={handleKeyDown}
          placeholder={
            isLoading
              ? 'جارٍ تحميل المنتجات...'
              : 'اختر منتجاً من القائمة أو ابحث بالاسم'
          }
          disabled={isLoading || !!loadError}
          className="flex-1 bg-transparent outline-none text-right text-sm disabled:text-gray-400"
        />

        {/* Selected SKU pill */}
        {selected?.sku && !open && (
          <span className="inline-flex items-center gap-1 text-xs font-mono bg-indigo-50 text-indigo-700 rounded-md px-2 py-0.5">
            {selected.sku}
          </span>
        )}
        {(selected || query) && (
          <button
            type="button"
            onClick={() => {
              onClear();
              setQuery('');
              setOpen(false);
            }}
            className="text-gray-400 hover:text-gray-600 p-1 -m-1"
            aria-label="مسح"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Helper text under the control */}
      {loadError ? (
        <p className="mt-1 text-xs text-red-600">
          تعذّر تحميل قائمة المنتجات: {loadError}
        </p>
      ) : selected ? (
        <p className="mt-1 text-xs text-gray-500">
          {selected.sku ? (
            <>
              الكود: <span className="font-mono">{selected.sku}</span>
            </>
          ) : (
            <span className="text-amber-600">
              هذا المنتج لا يملك كود (SKU) — لن يستطيع النموذج التعامل معه.
            </span>
          )}
          {supportsModelCheck && selected.sku && !modelCodes.has(selected.sku) && (
            <span className="text-amber-600 mr-2">
              — غير موجود في قاعدة بيانات النموذج
            </span>
          )}
        </p>
      ) : null}

      {/* Dropdown */}
      {open && !isLoading && !loadError && (
        <div className="absolute z-20 mt-1 w-full bg-white border border-gray-200 rounded-lg shadow-lg max-h-72 overflow-auto">
          {filtered.length === 0 ? (
            <div className="px-4 py-6 text-center text-sm text-gray-500">
              لا توجد منتجات مطابقة
            </div>
          ) : (
            <ul>
              {filtered.map((p, idx) => {
                const isSelected = (p.sku ?? '') === selectedCode && !!p.sku;
                const isHighlighted = idx === highlightIdx;
                const supported = isSupported(p);
                return (
                  <li
                    key={p.id}
                    onMouseEnter={() => setHighlightIdx(idx)}
                    onMouseDown={(e) => {
                      // mousedown (not click) so input blur doesn't cancel us.
                      e.preventDefault();
                      pick(p);
                    }}
                    className={`flex items-center justify-between gap-3 px-4 py-2.5 cursor-pointer text-right ${
                      isHighlighted ? 'bg-indigo-50' : ''
                    }`}
                  >
                    <div className="min-w-0 flex-1">
                      <div className="text-sm text-gray-900 truncate">
                        {p.name}
                      </div>
                      <div className="text-xs text-gray-500 font-mono flex items-center gap-2 flex-wrap">
                        {p.sku ? (
                          <span>{p.sku}</span>
                        ) : (
                          <span className="text-amber-600">بدون كود</span>
                        )}
                        {p.manufacturer && (
                          <span className="text-gray-400">· {p.manufacturer}</span>
                        )}
                        {!supported && p.sku && (
                          <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-amber-50 text-amber-700 text-[10px] font-sans">
                            غير مدعوم من النموذج
                          </span>
                        )}
                      </div>
                    </div>
                    {isSelected && (
                      <Check className="w-4 h-4 text-indigo-600 flex-shrink-0" />
                    )}
                  </li>
                );
              })}
            </ul>
          )}
          {products.length > filtered.length && (
            <div className="px-4 py-2 text-xs text-gray-400 border-t border-gray-100">
              عرض {filtered.length} من أصل {products.length} منتج
              {query.trim() === '' && ' — اكتب للبحث في كامل القائمة'}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

// ── Skeleton loader ─────────────────────────────────────────────────────────
function ForecastSkeleton() {
  return (
    <div className="space-y-6 animate-pulse">
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 h-24" />
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {[0, 1, 2, 3].map((i) => (
          <div
            key={i}
            className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 h-36"
          >
            <div className="w-12 h-12 rounded-xl bg-gray-200 mb-4" />
            <div className="h-6 bg-gray-200 rounded w-1/2 mb-2" />
            <div className="h-4 bg-gray-100 rounded w-3/4" />
          </div>
        ))}
      </div>
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 h-64">
        <div className="h-5 bg-gray-200 rounded w-1/3 mb-4" />
        {[0, 1, 2, 3].map((i) => (
          <div key={i} className="h-6 bg-gray-100 rounded mb-3" />
        ))}
      </div>
    </div>
  );
}
