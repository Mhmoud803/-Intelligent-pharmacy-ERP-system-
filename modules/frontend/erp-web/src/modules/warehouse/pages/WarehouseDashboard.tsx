import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ClipboardCheck,
  ArrowRightLeft,
  AlertTriangle,
  Building2,
  RefreshCw,
  Loader2,
  AlertCircle,
  ShieldCheck,
  CheckCircle,
  XCircle,
  Truck,
  ListChecks,
  ShoppingCart,
  Package,
} from 'lucide-react';
import { toast } from 'sonner';
import { dashboardApi, type DashboardData } from '../api/warehouseApi';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

// ── Skeleton loader ─────────────────────────────────────

function SkeletonCard() {
  return (
    <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 animate-pulse">
      <div className="flex items-center justify-between mb-5">
        <div className="w-12 h-12 rounded-lg bg-gray-200" />
        <div className="w-16 h-4 rounded bg-gray-200" />
      </div>
      <div className="w-24 h-4 rounded bg-gray-200 mb-3" />
      <div className="w-12 h-8 rounded bg-gray-200 mb-4" />
      <div className="space-y-2">
        <div className="w-full h-3 rounded bg-gray-100" />
        <div className="w-3/4 h-3 rounded bg-gray-100" />
      </div>
    </div>
  );
}

// ══════════════════════════════════════════════════════════

export default function WarehouseDashboard() {
  const navigate = useNavigate();
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const fetchDashboard = useCallback(async (silent = false) => {
    try {
      if (!silent) setLoading(true);
      else setRefreshing(true);
      setError(null);
      const result = await dashboardApi.get();
      setData(result);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      if (silent) toast.error(msg);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => { fetchDashboard(); }, [fetchDashboard]);

  // Auto-refresh every 30 seconds
  useEffect(() => {
    const interval = setInterval(() => fetchDashboard(true), 30000);
    return () => clearInterval(interval);
  }, [fetchDashboard]);

  // ── Error state ──────────────────────────────────────

  if (error && !data) {
    return (
      <div className="space-y-8">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">لوحة تحكم المستودع</h1>
          <p className="text-gray-500 mt-1">نظرة عامة على عمليات المستودع والفروع</p>
        </div>
        <div className="flex flex-col items-center justify-center py-24 text-red-500">
          <AlertCircle className="w-12 h-12 mb-3" />
          <p className="text-lg font-medium">حدث خطأ في تحميل البيانات</p>
          <p className="text-sm mt-1 text-gray-500">{error}</p>
          <button
            onClick={() => fetchDashboard()}
            className="mt-4 px-6 py-2.5 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors"
          >
            إعادة المحاولة
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">لوحة تحكم المستودع</h1>
          <p className="text-gray-500 mt-1">نظرة عامة على عمليات المستودع والفروع</p>
        </div>
        <button
          onClick={() => fetchDashboard(true)}
          disabled={refreshing}
          className="flex items-center gap-2 text-gray-600 hover:text-gray-800 px-4 py-2.5 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors disabled:opacity-50"
        >
          <RefreshCw className={`w-4 h-4 ${refreshing ? 'animate-spin' : ''}`} />
          تحديث البيانات
        </button>
      </div>

      {/* KPI Cards */}
      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          {[1, 2, 3, 4].map((i) => <SkeletonCard key={i} />)}
        </div>
      ) : data && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">

          {/* ── Card 1: Receipts ─────────────────── */}
          <button
            onClick={() => navigate('/warehouse/receipts')}
            className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 text-right hover:border-blue-300 hover:shadow-md transition-all group"
          >
            <div className="flex items-center justify-between mb-4">
              <div className="p-3 rounded-lg bg-blue-100 group-hover:bg-blue-200 transition-colors">
                <ClipboardCheck className="w-6 h-6 text-blue-700" />
              </div>
              <span className="text-xs text-gray-400">انقر للتفاصيل</span>
            </div>
            <p className="text-sm text-gray-500 mb-1">الاستلامات</p>
            <p className="text-3xl font-bold text-gray-900 mb-4">{data.receipts.total}</p>
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-orange-600">
                  <ShieldCheck className="w-3.5 h-3.5" />
                  قيد الفحص
                </span>
                <span className="font-semibold text-orange-700 bg-orange-50 px-2 py-0.5 rounded-full text-xs">{data.receipts.blocked}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-green-600">
                  <CheckCircle className="w-3.5 h-3.5" />
                  تم الإفراج
                </span>
                <span className="font-semibold text-green-700 bg-green-50 px-2 py-0.5 rounded-full text-xs">{data.receipts.released}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-red-600">
                  <XCircle className="w-3.5 h-3.5" />
                  مرفوض
                </span>
                <span className="font-semibold text-red-700 bg-red-50 px-2 py-0.5 rounded-full text-xs">{data.receipts.rejected}</span>
              </div>
            </div>
          </button>

          {/* ── Card 2: Transfers ────────────────── */}
          <button
            onClick={() => navigate('/warehouse/transfers')}
            className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 text-right hover:border-green-300 hover:shadow-md transition-all group"
          >
            <div className="flex items-center justify-between mb-4">
              <div className="p-3 rounded-lg bg-green-100 group-hover:bg-green-200 transition-colors">
                <ArrowRightLeft className="w-6 h-6 text-green-700" />
              </div>
              <span className="text-xs text-gray-400">انقر للتفاصيل</span>
            </div>
            <p className="text-sm text-gray-500 mb-1">التحويلات</p>
            <p className="text-3xl font-bold text-gray-900 mb-4">{data.transfers.inTransit + data.transfers.completed}</p>
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-blue-600">
                  <Truck className="w-3.5 h-3.5" />
                  قيد النقل
                </span>
                <span className="font-semibold text-blue-700 bg-blue-50 px-2 py-0.5 rounded-full text-xs">{data.transfers.inTransit}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-green-600">
                  <CheckCircle className="w-3.5 h-3.5" />
                  مكتملة
                </span>
                <span className="font-semibold text-green-700 bg-green-50 px-2 py-0.5 rounded-full text-xs">{data.transfers.completed}</span>
              </div>
            </div>
          </button>

          {/* ── Card 3: Stock Requests ───────────── */}
          <button
            onClick={() => navigate('/warehouse/requests')}
            className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 text-right hover:border-purple-300 hover:shadow-md transition-all group"
          >
            <div className="flex items-center justify-between mb-4">
              <div className="p-3 rounded-lg bg-purple-100 group-hover:bg-purple-200 transition-colors">
                <ListChecks className="w-6 h-6 text-purple-700" />
              </div>
              <span className="text-xs text-gray-400">انقر للتفاصيل</span>
            </div>
            <p className="text-sm text-gray-500 mb-1">طلبات المخزون</p>
            <p className="text-3xl font-bold text-gray-900 mb-4">
              {data.stockRequests.pending + data.stockRequests.fulfilled + data.stockRequests.redirected + data.stockRequests.escalated}
            </p>
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-gray-500">
                  <Loader2 className="w-3.5 h-3.5" />
                  قيد المعالجة
                </span>
                <span className="font-semibold text-gray-600 bg-gray-100 px-2 py-0.5 rounded-full text-xs">{data.stockRequests.pending}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-green-600">
                  <CheckCircle className="w-3.5 h-3.5" />
                  تم التوريد
                </span>
                <span className="font-semibold text-green-700 bg-green-50 px-2 py-0.5 rounded-full text-xs">{data.stockRequests.fulfilled}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-blue-600">
                  <Building2 className="w-3.5 h-3.5" />
                  تحويل فرعي
                </span>
                <span className="font-semibold text-blue-700 bg-blue-50 px-2 py-0.5 rounded-full text-xs">{data.stockRequests.redirected}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="flex items-center gap-1.5 text-red-700">
                  <ShoppingCart className="w-3.5 h-3.5" />
                  طلب شراء
                </span>
                <span className="font-semibold text-red-800 bg-red-50 px-2 py-0.5 rounded-full text-xs">{data.stockRequests.escalated}</span>
              </div>
            </div>
          </button>

          {/* ── Card 4: Low Stock Alert ──────────── */}
          <button
            onClick={() => navigate('/warehouse/nodes')}
            className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 text-right hover:border-red-300 hover:shadow-md transition-all group"
          >
            <div className="flex items-center justify-between mb-4">
              <div className={`p-3 rounded-lg transition-colors ${data.lowStockCount > 0 ? 'bg-red-100 group-hover:bg-red-200' : 'bg-gray-100 group-hover:bg-gray-200'}`}>
                <AlertTriangle className={`w-6 h-6 ${data.lowStockCount > 0 ? 'text-red-700' : 'text-gray-500'}`} />
              </div>
              <span className="text-xs text-gray-400">انقر للتفاصيل</span>
            </div>
            <p className="text-sm text-gray-500 mb-1">تنبيهات المخزون المنخفض</p>
            <p className={`text-3xl font-bold mb-4 ${data.lowStockCount > 0 ? 'text-red-700' : 'text-gray-900'}`}>
              {data.lowStockCount}
            </p>
            <div className="text-sm text-gray-500">
              {data.lowStockCount > 0 ? (
                <p className="flex items-center gap-1.5 text-red-600">
                  <AlertTriangle className="w-3.5 h-3.5" />
                  {data.lowStockCount} منتج تحت حد إعادة الطلب
                </p>
              ) : (
                <p className="flex items-center gap-1.5 text-green-600">
                  <CheckCircle className="w-3.5 h-3.5" />
                  جميع المنتجات ضمن الحدود الطبيعية
                </p>
              )}
            </div>
          </button>

        </div>
      )}

      {/* Quick Actions */}
      <div>
        <h2 className="text-lg font-semibold text-gray-900 mb-4">إجراءات سريعة</h2>
        <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
          {[
            { title: 'استلام بضائع', desc: 'إنشاء سجل استلام من أمر شراء', icon: ClipboardCheck, path: '/warehouse/receipts', border: 'border-blue-200 hover:border-blue-400 hover:bg-blue-50' },
            { title: 'تحويل منتجات', desc: 'نقل منتجات بين المستودعات', icon: ArrowRightLeft, path: '/warehouse/transfers', border: 'border-green-200 hover:border-green-400 hover:bg-green-50' },
            { title: 'إدارة الفروع', desc: 'عرض فروع الصيدليات ومخزونها', icon: Building2, path: '/warehouse/nodes', border: 'border-purple-200 hover:border-purple-400 hover:bg-purple-50' },
            { title: 'مستويات المخزون', desc: 'التحقق من حدود إعادة الطلب', icon: Package, path: '/warehouse/reorder', border: 'border-amber-200 hover:border-amber-400 hover:bg-amber-50' },
          ].map((action) => {
            const Icon = action.icon;
            return (
              <button
                key={action.title}
                onClick={() => navigate(action.path)}
                className={`bg-white rounded-xl border-2 p-5 text-right transition-all duration-200 ${action.border}`}
              >
                <Icon className="w-7 h-7 text-gray-700 mb-2" />
                <h3 className="font-semibold text-gray-900 mb-1 text-sm">{action.title}</h3>
                <p className="text-xs text-gray-500">{action.desc}</p>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}
