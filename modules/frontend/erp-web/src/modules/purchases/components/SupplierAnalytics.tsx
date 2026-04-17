import { useEffect, useState } from 'react';
import {
  Star,
  TrendingUp,
  Package,
  Loader2,
  AlertCircle,
  Info,
  Building2,
} from 'lucide-react';
import { supplierAPI, type Supplier } from '../services/api';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export function SupplierAnalytics() {
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        setLoading(true);
        setError(null);
        const data = await supplierAPI.getAll();
        if (!cancelled) setSuppliers(Array.isArray(data) ? data : []);
      } catch (err: any) {
        if (!cancelled) setError(getErrorMessage(err));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const activeCount = suppliers.filter((s) => s.activeStatus === 'ACTIVE').length;
  const avgRating =
    suppliers.length === 0
      ? 0
      : suppliers.reduce((acc, s) => acc + (s.rating ?? 0), 0) / suppliers.length;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
        <p className="text-gray-600">مقارنة شاملة لأداء الموردين لتسهيل اتخاذ القرارات</p>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-indigo-50 to-purple-50 border border-indigo-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <TrendingUp className="w-5 h-5 text-indigo-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-indigo-900 font-medium mb-1">بيانات الموردين</p>
            <p className="text-indigo-700 text-sm">
              يعرض هذا القسم بيانات الموردين المسجلين في النظام. مقاييس الأداء التفصيلية
              (التسليم في الموعد، معدل العيوب، وقت الاستجابة) ستتوفر لاحقًا عند إضافة خدمة
              التحليلات إلى الواجهة الخلفية.
            </p>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <Loader2 className="w-10 h-10 animate-spin mb-3" />
          <p className="text-lg">جاري التحميل...</p>
        </div>
      ) : error ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <AlertCircle className="w-10 h-10 text-red-500 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">تعذّر تحميل بيانات الموردين</p>
          <p className="text-sm text-gray-500 mt-1">{error}</p>
        </div>
      ) : suppliers.length === 0 ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <Building2 className="w-12 h-12 text-gray-400 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">لا يوجد موردون مسجّلون بعد</p>
          <p className="text-sm text-gray-500 mt-1">
            أضف موردين من قسم المشتريات لبدء تتبّع أدائهم.
          </p>
        </div>
      ) : (
        <>
          {/* KPI Row (real) */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-blue-100 rounded-xl">
                  <Building2 className="w-6 h-6 text-blue-600" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">إجمالي الموردين</div>
                  <div className="text-2xl font-bold text-gray-900">{suppliers.length}</div>
                </div>
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-green-100 rounded-xl">
                  <Package className="w-6 h-6 text-green-600" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">موردون نشطون</div>
                  <div className="text-2xl font-bold text-gray-900">{activeCount}</div>
                </div>
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-3 bg-yellow-100 rounded-xl">
                  <Star className="w-6 h-6 text-yellow-600 fill-yellow-500" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">متوسط التقييم</div>
                  <div className="text-2xl font-bold text-gray-900">
                    {avgRating.toFixed(1)}
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Suppliers table (real) */}
          <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
            <div className="p-6 border-b border-gray-200">
              <h3 className="text-gray-900">قائمة الموردين</h3>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50">
                  <tr>
                    <th className="px-6 py-3 text-right text-gray-700">المورد</th>
                    <th className="px-6 py-3 text-right text-gray-700">الدولة</th>
                    <th className="px-6 py-3 text-right text-gray-700">البريد الإلكتروني</th>
                    <th className="px-6 py-3 text-right text-gray-700">الهاتف</th>
                    <th className="px-6 py-3 text-right text-gray-700">العملة</th>
                    <th className="px-6 py-3 text-right text-gray-700">التقييم</th>
                    <th className="px-6 py-3 text-right text-gray-700">الحالة</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {suppliers.map((s) => (
                    <tr
                      key={s.supplierId}
                      className="hover:bg-gray-50 transition-colors"
                    >
                      <td className="px-6 py-4 font-medium text-gray-900">
                        {s.supplierName}
                      </td>
                      <td className="px-6 py-4 text-gray-600">{s.country || '—'}</td>
                      <td className="px-6 py-4 text-gray-600">{s.supplierEmail}</td>
                      <td className="px-6 py-4 text-gray-600">{s.supplierPhone || '—'}</td>
                      <td className="px-6 py-4 text-gray-600">{s.currency}</td>
                      <td className="px-6 py-4">
                        {s.rating != null ? (
                          <div className="flex items-center gap-1">
                            <Star className="w-4 h-4 text-yellow-500 fill-yellow-500" />
                            <span className="font-medium text-gray-900">
                              {s.rating.toFixed(1)}
                            </span>
                          </div>
                        ) : (
                          <span className="text-gray-400">—</span>
                        )}
                      </td>
                      <td className="px-6 py-4">
                        <span
                          className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium ${
                            s.activeStatus === 'ACTIVE'
                              ? 'bg-green-100 text-green-700'
                              : 'bg-gray-100 text-gray-600'
                          }`}
                        >
                          {s.activeStatus === 'ACTIVE' ? 'نشط' : 'غير نشط'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Placeholder notice for missing analytics */}
          <div className="bg-gray-50 border border-gray-200 rounded-xl p-6 text-center">
            <Info className="w-8 h-8 text-gray-400 mx-auto mb-2" />
            <p className="text-gray-700 font-medium mb-1">
              مقاييس الأداء التفصيلية غير متوفرة حاليًا
            </p>
            <p className="text-sm text-gray-500">
              سيتم عرض معدل التسليم في الموعد، درجة الجودة، ووقت الاستجابة عند إضافة خدمة
              التحليلات في الواجهة الخلفية.
            </p>
          </div>
        </>
      )}
    </div>
  );
}
