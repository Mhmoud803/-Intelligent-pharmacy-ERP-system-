import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Star, TrendingUp, TrendingDown, Package, CheckCircle, AlertTriangle, RefreshCw, Zap } from 'lucide-react';
import { BarChart, Bar, RadarChart, PolarGrid, PolarAngleAxis, PolarRadiusAxis, Radar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

// ─── Types ────────────────────────────────────────────────────────────────────
interface RadarPoint { metric: string; score: number; }
interface SupplierKpis { onTimeRate: number; fillRate: number; qualityRate: number; avgPrice: number; onTimeTrend: number; qualityTrend: number; }
interface PerformanceScores { delivery: number; fill: number; quality: number; price: number; deliveryTrend: number; qualityTrend: number; }
interface SupplierItem {
  rank: number; supplierId: string; name: string; ccScore: number;
  rating: number; trend: string; totalOrders: number; totalValue: number;
  kpis: SupplierKpis; performanceScores: PerformanceScores; radarData: RadarPoint[];
}
interface AnalyticsSummary { avgOnTimeRate: number; avgQualityRate: number; avgFillRate: number; avgRating: number; totalSuppliersAnalyzed: number; topSupplierName: string; }
interface AnalyticsResponse { status: string; dataSource: string; generatedAt: string; computedInSec: number; suppliers: SupplierItem[]; summary: AnalyticsSummary; }

// ─── API ──────────────────────────────────────────────────────────────────────
const API_BASE = 'http://localhost:8080/api';

async function fetchAnalytics(): Promise<AnalyticsResponse> {
  const res = await fetch(`${API_BASE}/suppliers/analytics`);
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return res.json();
}

async function refreshAnalytics(): Promise<AnalyticsResponse> {
  const res = await fetch(`${API_BASE}/suppliers/analytics/refresh`, { method: 'POST' });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return res.json();
}

// ─── Component ────────────────────────────────────────────────────────────────
export function SupplierAnalytics() {
  const queryClient = useQueryClient();
  const [selectedSupplierIdx, setSelectedSupplierIdx] = useState(0);

  const { data, isLoading, isError, error } = useQuery<AnalyticsResponse>({
    queryKey: ['supplier-analytics'],
    queryFn: fetchAnalytics,
    staleTime: 5 * 60 * 1000,
    retry: 1,
  });

  const refreshMutation = useMutation({
    mutationFn: refreshAnalytics,
    onSuccess: (newData) => {
      queryClient.setQueryData(['supplier-analytics'], newData);
      setSelectedSupplierIdx(0);
      toast.success('تم تحديث التحليل بنجاح');
    },
    onError: (err: Error) => {
      toast.error(`فشل تحديث التحليل: ${err.message}`);
    },
  });

  // ── Loading ────────────────────────────────────────────────────────────────
  if (isLoading) {
    return (
      <div className="space-y-6">
        <div>
          <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
          <p className="text-gray-600">مقارنة شاملة لأداء الموردين لتسهيل اتخاذ القرارات</p>
        </div>
        <div className="flex flex-col items-center justify-center py-32 gap-4 text-indigo-600">
          <div className="w-12 h-12 border-4 border-indigo-200 border-t-indigo-600 rounded-full animate-spin" />
          <p className="text-lg font-medium">جارٍ تشغيل نموذج الذكاء الاصطناعي…</p>
          <p className="text-sm text-gray-500">PCA + Fuzzy TOPSIS</p>
        </div>
      </div>
    );
  }

  // ── Error ──────────────────────────────────────────────────────────────────
  if (isError || !data) {
    return (
      <div className="space-y-6">
        <div>
          <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
        </div>
        <div className="bg-red-50 border border-red-200 rounded-xl p-6 flex items-start gap-3">
          <AlertTriangle className="w-6 h-6 text-red-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="font-semibold text-red-800 mb-1">تعذّر تحميل بيانات التحليلات</p>
            <p className="text-sm text-red-700 mb-3">
              {(error as Error)?.message ?? 'خطأ غير معروف'}
            </p>
            <p className="text-xs text-red-600">
              تأكد من تشغيل خدمة الذكاء الاصطناعي على المنفذ 5001 وإعادة تشغيل الخادم الخلفي.
            </p>
          </div>
        </div>
      </div>
    );
  }

  const suppliers = data.suppliers;
  const summary = data.summary;
  const selectedSupplier = suppliers[selectedSupplierIdx];

  // Bar chart: top 5 suppliers KPIs
  const kpiBarData = suppliers.slice(0, 5).map(s => ({
    name: s.name.length > 14 ? s.name.slice(0, 14) + '…' : s.name,
    'التسليم': Math.round(s.kpis.onTimeRate),
    'الجودة': Math.round(s.kpis.qualityRate),
    'التعبئة': Math.round(s.kpis.fillRate),
  }));

  return (
    <div className="space-y-6" dir="rtl">
      {/* Header */}
      <div className="flex items-start justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
          <p className="text-gray-600">مقارنة شاملة لأداء الموردين بواسطة الذكاء الاصطناعي</p>
        </div>
        <button
          onClick={() => refreshMutation.mutate()}
          disabled={refreshMutation.isPending}
          className="flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 disabled:opacity-50 transition-colors text-sm"
        >
          <RefreshCw className={`w-4 h-4 ${refreshMutation.isPending ? 'animate-spin' : ''}`} />
          تحديث التحليل
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-indigo-50 to-purple-50 border border-indigo-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <Zap className="w-5 h-5 text-indigo-600 flex-shrink-0 mt-0.5" />
          <div className="flex-1">
            <p className="text-indigo-900 font-medium flex items-center gap-2">
              تحليل PCA + Fuzzy TOPSIS
              <span className="text-xs bg-indigo-100 text-indigo-700 px-2 py-0.5 rounded-full">
                {summary.totalSuppliersAnalyzed} مورد
              </span>
            </p>
          </div>
        </div>
      </div>

      {/* Top Supplier Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {suppliers.slice(0, 4).map((supplier, index) => (
          <div
            key={supplier.supplierId}
            onClick={() => setSelectedSupplierIdx(index)}
            className={`bg-white rounded-2xl p-6 shadow-lg hover:shadow-xl transition-all border-2 cursor-pointer ${
              selectedSupplierIdx === index ? 'border-indigo-400' : 'border-gray-200'
            }`}
          >
            <div className="flex items-start justify-between mb-4">
              <div className="flex items-center gap-2">
                <div className="w-12 h-12 bg-gradient-to-br from-blue-500 to-purple-600 rounded-xl flex items-center justify-center">
                  <span className="text-white font-bold text-lg">{supplier.rank}</span>
                </div>
                <div className="flex items-center gap-1">
                  <Star className="w-5 h-5 text-yellow-500 fill-yellow-500" />
                  <span className="font-bold text-gray-900">{supplier.rating.toFixed(1)}</span>
                </div>
              </div>
              {supplier.trend === 'up' ? (
                <div className="flex items-center gap-1 text-green-600 text-sm">
                  <TrendingUp className="w-4 h-4" /><span>↑</span>
                </div>
              ) : supplier.trend === 'down' ? (
                <div className="flex items-center gap-1 text-red-600 text-sm">
                  <TrendingDown className="w-4 h-4" /><span>↓</span>
                </div>
              ) : (
                <div className="text-gray-400 text-sm">−</div>
              )}
            </div>

            <h3 className="font-bold text-gray-900 mb-1 line-clamp-2 min-h-[3rem] text-sm">{supplier.name}</h3>
            <p className="text-xs text-indigo-500 mb-3">CC: {supplier.ccScore.toFixed(3)}</p>

            <div className="space-y-3">
              <div className="flex items-center justify-between text-sm">
                <span className="text-gray-600">إجمالي الطلبات</span>
                <span className="font-bold text-gray-900">{supplier.totalOrders}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="text-gray-600">القيمة الإجمالية</span>
                <span className="font-bold text-green-600">
                  {supplier.totalValue >= 1000
                    ? `${(supplier.totalValue / 1000).toFixed(0)}K`
                    : supplier.totalValue.toFixed(0)} ج.م
                </span>
              </div>
              <div className="pt-3 border-t border-gray-200">
                <div className="flex items-center justify-between text-xs mb-2">
                  <span className="text-gray-600">التسليم في الموعد</span>
                  <span className="font-medium text-gray-900">{supplier.kpis.onTimeRate.toFixed(1)}%</span>
                </div>
                <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
                  <div
                    className={`h-full rounded-full ${
                      supplier.kpis.onTimeRate >= 90 ? 'bg-green-500' :
                      supplier.kpis.onTimeRate >= 75 ? 'bg-yellow-500' : 'bg-red-500'
                    }`}
                    style={{ width: `${Math.min(supplier.kpis.onTimeRate, 100)}%` }}
                  />
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* KPI Bar Chart */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-1">مقارنة مؤشرات الأداء</h3>
          <p className="text-sm text-gray-500 mb-4">أفضل 5 موردين</p>
          <div dir="ltr">
            <ResponsiveContainer width="100%" height={340}>
              <BarChart data={kpiBarData} layout="vertical" margin={{ top: 5, right: 20, left: 10, bottom: 30 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" horizontal={false} />
                <XAxis type="number" domain={[0, 100]} stroke="#6b7280" tick={{ fontSize: 11 }} tickCount={6} />
                <YAxis type="category" dataKey="name" stroke="#6b7280" width={130} tick={{ fontSize: 11, fill: '#374151' }} />
                <Tooltip contentStyle={{ backgroundColor: '#fff', border: '1px solid #e5e7eb', borderRadius: '8px' }} />
                <Legend wrapperStyle={{ paddingTop: '12px', direction: 'rtl', fontSize: '13px' }} />
                <Bar dataKey="التسليم" fill="#3b82f6" radius={[0, 4, 4, 0]} maxBarSize={16} />
                <Bar dataKey="الجودة" fill="#10b981" radius={[0, 4, 4, 0]} maxBarSize={16} />
                <Bar dataKey="التعبئة" fill="#8b5cf6" radius={[0, 4, 4, 0]} maxBarSize={16} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Radar for selected supplier */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-1">تحليل أداء المورد</h3>
          <p className="text-sm text-indigo-600 mb-4 truncate" title={selectedSupplier.name}>{selectedSupplier.name}</p>
          <div dir="ltr">
            <ResponsiveContainer width="100%" height={320}>
              <RadarChart data={selectedSupplier.radarData} outerRadius="58%" margin={{ top: 20, right: 30, bottom: 20, left: 30 }}>
                <PolarGrid stroke="#e5e7eb" />
                <PolarAngleAxis
                  dataKey="metric"
                  tick={{ fontSize: 10, fill: '#374151' }}
                  tickLine={false}
                />
                <PolarRadiusAxis angle={90} domain={[0, 100]} stroke="#9ca3af" tick={{ fontSize: 9 }} tickCount={4} />
                <Radar name={selectedSupplier.name} dataKey="score" stroke="#3b82f6" fill="#3b82f6" fillOpacity={0.25} />
                <Tooltip contentStyle={{ backgroundColor: '#fff', border: '1px solid #e5e7eb', borderRadius: '8px' }} />
              </RadarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Detailed Table */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h3 className="text-gray-900">مقارنة تفصيلية للموردين</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">الترتيب</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">المورد</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">التقييم</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">الطلبات</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">القيمة الإجمالية</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">التسليم في الموعد</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">الجودة</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">معدل التعبئة</th>
                <th className="px-4 py-3 text-right text-gray-700 text-sm">CC Score</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {suppliers.map((supplier) => (
                <tr
                  key={supplier.supplierId}
                  className={`hover:bg-gray-50 transition-colors cursor-pointer ${
                    selectedSupplierIdx === supplier.rank - 1 ? 'bg-indigo-50' : ''
                  }`}
                  onClick={() => setSelectedSupplierIdx(Math.min(supplier.rank - 1, 3))}
                >
                  <td className="px-4 py-3">
                    <span className="w-7 h-7 rounded-full bg-gradient-to-br from-blue-500 to-purple-600 text-white text-xs font-bold flex items-center justify-center">
                      {supplier.rank}
                    </span>
                  </td>
                  <td className="px-4 py-3 font-medium text-gray-900 text-sm">{supplier.name}</td>
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-1">
                      <Star className="w-4 h-4 text-yellow-500 fill-yellow-500" />
                      <span className="font-medium text-gray-900 text-sm">{supplier.rating.toFixed(1)}</span>
                    </div>
                  </td>
                  <td className="px-4 py-3 text-gray-600 text-sm">{supplier.totalOrders}</td>
                  <td className="px-4 py-3 font-medium text-green-600 text-sm">
                    {supplier.totalValue >= 1000
                      ? `${(supplier.totalValue / 1000).toFixed(0)}K`
                      : supplier.totalValue.toFixed(0)} ج.م
                  </td>
                  <td className="px-4 py-3">
                    <span className={`font-medium text-sm ${
                      supplier.kpis.onTimeRate >= 90 ? 'text-green-600' :
                      supplier.kpis.onTimeRate >= 75 ? 'text-yellow-600' : 'text-red-600'
                    }`}>
                      {supplier.kpis.onTimeRate.toFixed(1)}%
                    </span>
                  </td>
                  <td className="px-4 py-3 font-medium text-gray-900 text-sm">{supplier.kpis.qualityRate.toFixed(1)}%</td>
                  <td className="px-4 py-3 font-medium text-gray-900 text-sm">{supplier.kpis.fillRate.toFixed(1)}%</td>
                  <td className="px-4 py-3">
                    <span className="font-mono text-indigo-600 text-sm">{supplier.ccScore.toFixed(3)}</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Summary KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-green-100 rounded-xl">
              <CheckCircle className="w-6 h-6 text-green-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط التسليم في الموعد</div>
              <div className="text-2xl font-bold text-gray-900">{summary.avgOnTimeRate.toFixed(1)}%</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">عبر {summary.totalSuppliersAnalyzed} مورد محلل</p>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-blue-100 rounded-xl">
              <Package className="w-6 h-6 text-blue-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط الجودة</div>
              <div className="text-2xl font-bold text-gray-900">{summary.avgQualityRate.toFixed(1)}%</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">معدل قبول الشحنات من المرة الأولى</p>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-indigo-100 rounded-xl">
              <TrendingUp className="w-6 h-6 text-indigo-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">أفضل مورد</div>
              <div className="text-lg font-bold text-gray-900 leading-tight">{summary.topSupplierName}</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">متوسط تقييم: {summary.avgRating.toFixed(2)} / 5</p>
        </div>
      </div>
    </div>
  );
}
