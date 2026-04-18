import { useEffect, useState } from 'react';
import {
  Star,
  TrendingUp,
  ShieldCheck,
  Loader2,
  AlertCircle,
  RefreshCw,
} from 'lucide-react';
import {
  supplierAPI,
  type SupplierAnalyticsResponse,
} from '../services/api';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export function SupplierAnalytics() {
  const [analytics, setAnalytics] = useState<SupplierAnalyticsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchAnalytics = async () => {
    setLoading(true);
    setError(null);
    const data = await supplierAPI.getAnalytics();
    setAnalytics(data);
    setLoading(false);
  };

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const data = await supplierAPI.getAnalytics();
        if (!cancelled) {
          setAnalytics(data);
          setLoading(false);
        }
      } catch (err: any) {
        if (!cancelled) setError(getErrorMessage(err));
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const summary = analytics?.summary;
  const suppliers = analytics?.suppliers ?? [];

  const handleRefresh = async () => {
    try {
      setRefreshing(true);
      setError(null);
      const data = await supplierAPI.refreshAnalytics();
      setAnalytics(data);
    } catch (err: any) {
      setError(getErrorMessage(err));
    } finally {
      setRefreshing(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-4">
        <div>
        <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
        <p className="text-gray-600">مقارنة شاملة لأداء الموردين لتسهيل اتخاذ القرارات</p>
        </div>
        <button
          onClick={handleRefresh}
          disabled={refreshing || loading}
          className="px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition-colors disabled:opacity-60 flex items-center gap-2"
        >
          {refreshing ? <Loader2 className="w-4 h-4 animate-spin" /> : <RefreshCw className="w-4 h-4" />}
          تحديث التحليل
        </button>
      </div>

      {loading ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <Loader2 className="w-10 h-10 animate-spin mb-3" />
          <p className="text-lg">جاري التحميل...</p>
        </div>
      ) : error ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <AlertCircle className="w-10 h-10 text-red-500 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">تعذّر تحميل تحليلات الموردين</p>
          <p className="text-sm text-gray-500 mt-1">{error}</p>
          <button
            onClick={fetchAnalytics}
            className="mt-4 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition-colors"
          >
            إعادة المحاولة
          </button>
        </div>
      ) : !analytics || suppliers.length === 0 ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <AlertCircle className="w-12 h-12 text-gray-400 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">لا توجد نتائج تحليل متاحة</p>
          <p className="text-sm text-gray-500 mt-1">
            تأكد من توفر بيانات الأداء ثم أعد تشغيل التحليل.
          </p>
        </div>
      ) : (
        <>
          <div className="bg-indigo-50 border border-indigo-200 rounded-xl p-4 text-sm text-indigo-800">
            مصدر البيانات: <span className="font-semibold">{analytics.dataSource || 'غير محدد'}</span>
            {' '}• تاريخ التوليد: <span className="font-semibold">{analytics.generatedAt || '—'}</span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-blue-100 rounded-xl">
                  <TrendingUp className="w-6 h-6 text-blue-600" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">الموردون المحلّلون</div>
                  <div className="text-2xl font-bold text-gray-900">{summary?.totalSuppliersAnalyzed ?? suppliers.length}</div>
                </div>
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-green-100 rounded-xl">
                  <ShieldCheck className="w-6 h-6 text-green-600" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">متوسط جودة الموردين</div>
                  <div className="text-2xl font-bold text-gray-900">{summary?.avgQualityRate?.toFixed(1) ?? '0.0'}%</div>
                </div>
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-yellow-100 rounded-xl">
                  <Star className="w-6 h-6 text-yellow-600 fill-yellow-500" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">متوسط التقييم الذكي</div>
                  <div className="text-2xl font-bold text-gray-900">
                    {summary?.avgRating?.toFixed(2) ?? '0.00'}
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
            <div className="p-6 border-b border-gray-200">
              <h3 className="text-gray-900">نتائج التحليل والترتيب</h3>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50">
                  <tr>
                    <th className="px-6 py-3 text-right text-gray-700">الترتيب</th>
                    <th className="px-6 py-3 text-right text-gray-700">المورد</th>
                    <th className="px-6 py-3 text-right text-gray-700">CC Score</th>
                    <th className="px-6 py-3 text-right text-gray-700">التقييم</th>
                    <th className="px-6 py-3 text-right text-gray-700">التسليم في الموعد</th>
                    <th className="px-6 py-3 text-right text-gray-700">الجودة</th>
                    <th className="px-6 py-3 text-right text-gray-700">إجمالي قيمة الطلبات</th>
                    <th className="px-6 py-3 text-right text-gray-700">التقييم</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {suppliers.map((s) => (
                    <tr
                      key={`${s.supplierId}-${s.rank}`}
                      className="hover:bg-gray-50 transition-colors"
                    >
                      <td className="px-6 py-4 font-semibold text-indigo-700">#{s.rank}</td>
                      <td className="px-6 py-4 font-medium text-gray-900">
                        {s.name}
                      </td>
                      <td className="px-6 py-4 text-gray-700">{s.ccScore?.toFixed(4) ?? '—'}</td>
                      <td className="px-6 py-4 text-gray-700">{s.rating?.toFixed(1) ?? '—'}</td>
                      <td className="px-6 py-4 text-gray-700">{s.kpis?.onTimeRate?.toFixed(1) ?? '—'}%</td>
                      <td className="px-6 py-4 text-gray-700">{s.kpis?.qualityRate?.toFixed(1) ?? '—'}%</td>
                      <td className="px-6 py-4 text-gray-700">{s.totalValue?.toLocaleString('ar-EG') ?? '—'}</td>
                      <td className="px-6 py-4">
                        <span
                          className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium ${
                            s.trend === 'up'
                              ? 'bg-green-100 text-green-700'
                              : s.trend === 'down'
                                ? 'bg-red-100 text-red-700'
                                : 'bg-gray-100 text-gray-600'
                          }`}
                        >
                          {s.trend === 'up' ? 'تحسن' : s.trend === 'down' ? 'انخفاض' : 'مستقر'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
