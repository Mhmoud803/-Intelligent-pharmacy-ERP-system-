import { useEffect, useState } from 'react';
import {
  FileText,
  Download,
  Package,
  DollarSign,
  Clock,
  CheckCircle,
  Loader2,
  AlertCircle,
  Info,
} from 'lucide-react';
import {
  supplierAPI,
  rfqAPI,
  purchaseOrderAPI,
  warehouseRequestAPI,
  type PO,
  type RFQ,
  type Supplier,
  type WarehouseRequest,
} from '../services/api';

interface ReportSnapshot {
  totalSuppliers: number;
  activeSuppliers: number;
  totalRFQs: number;
  activeRFQs: number;
  totalPurchaseOrders: number;
  totalPOValue: number;
  pendingWarehouseRequests: number;
  totalWarehouseRequests: number;
  poStatusCounts: Record<string, number>;
}

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

function buildSnapshot(
  suppliers: Supplier[],
  rfqs: RFQ[],
  pos: PO[],
  requests: WarehouseRequest[]
): ReportSnapshot {
  const poStatusCounts: Record<string, number> = {};
  let totalPOValue = 0;
  for (const po of pos) {
    const key = po.status ?? 'UNKNOWN';
    poStatusCounts[key] = (poStatusCounts[key] ?? 0) + 1;
    totalPOValue += po.grandTotal ?? po.totalAmount ?? 0;
  }

  const activeRFQStatuses = new Set(['DRAFT', 'PENDING_APPROVAL', 'QUOTED']);

  return {
    totalSuppliers: suppliers.length,
    activeSuppliers: suppliers.filter((s) => s.activeStatus === 'ACTIVE').length,
    totalRFQs: rfqs.length,
    activeRFQs: rfqs.filter((r) => activeRFQStatuses.has(r.status)).length,
    totalPurchaseOrders: pos.length,
    totalPOValue,
    pendingWarehouseRequests: requests.filter((r) => r.status === 'pending').length,
    totalWarehouseRequests: requests.length,
    poStatusCounts,
  };
}

export function SupplyChainReports() {
  const [snapshot, setSnapshot] = useState<ReportSnapshot | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        setLoading(true);
        setError(null);
        const [suppliers, rfqs, pos, requests] = await Promise.all([
          supplierAPI.getAll().catch(() => [] as Supplier[]),
          rfqAPI.getAll().catch(() => [] as RFQ[]),
          purchaseOrderAPI.getAll().catch(() => [] as PO[]),
          warehouseRequestAPI.getAll().catch(() => [] as WarehouseRequest[]),
        ]);
        if (!cancelled) setSnapshot(buildSnapshot(suppliers, rfqs, pos, requests));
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

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">تقارير سلسلة الإمداد</h1>
          <p className="text-gray-600">تقرير شامل لجميع العمليات والأنشطة</p>
        </div>
        <button
          disabled
          title="ميزة التصدير غير متاحة بعد"
          className="flex items-center gap-2 px-4 py-2 bg-gray-300 text-white rounded-lg cursor-not-allowed shadow-lg"
        >
          <Download className="w-5 h-5" />
          <span>تصدير التقرير الكامل</span>
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-teal-50 to-cyan-50 border border-teal-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <FileText className="w-5 h-5 text-teal-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-teal-900 font-medium mb-1">ملخّص العمليات</p>
            <p className="text-teal-700 text-sm">
              يعرض هذا القسم ملخّصًا حيًّا للعمليات الجارية: الموردين، طلبات الشراء، أوامر
              الشراء، وطلبات المستودع. ستتوفر المقاييس التفصيلية (الاتجاهات الشهرية،
              الامتثال، زمن التسليم) عند إضافة خدمة التحليلات إلى الواجهة الخلفية.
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
          <p className="text-lg font-medium text-gray-900">تعذّر تحميل التقارير</p>
          <p className="text-sm text-gray-500 mt-1">{error}</p>
        </div>
      ) : snapshot ? (
        <>
          {/* KPI cards */}
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            <SummaryCard
              icon={<Package className="w-6 h-6 text-blue-600" />}
              iconBg="bg-blue-100"
              label="إجمالي الموردين"
              value={snapshot.totalSuppliers.toString()}
              hint={`${snapshot.activeSuppliers} نشط`}
            />
            <SummaryCard
              icon={<FileText className="w-6 h-6 text-purple-600" />}
              iconBg="bg-purple-100"
              label="طلبات عروض الأسعار (RFQ)"
              value={snapshot.totalRFQs.toString()}
              hint={`${snapshot.activeRFQs} قيد المعالجة`}
            />
            <SummaryCard
              icon={<CheckCircle className="w-6 h-6 text-green-600" />}
              iconBg="bg-green-100"
              label="أوامر الشراء"
              value={snapshot.totalPurchaseOrders.toString()}
              hint={`${Object.keys(snapshot.poStatusCounts).length} حالات مختلفة`}
            />
            <SummaryCard
              icon={<DollarSign className="w-6 h-6 text-amber-600" />}
              iconBg="bg-amber-100"
              label="إجمالي قيمة أوامر الشراء"
              value={`${snapshot.totalPOValue.toLocaleString()} ج.م`}
            />
          </div>

          {/* PO status breakdown */}
          <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
            <div className="p-6 border-b border-gray-200">
              <h3 className="text-gray-900">توزيع أوامر الشراء حسب الحالة</h3>
            </div>
            {Object.keys(snapshot.poStatusCounts).length === 0 ? (
              <div className="p-10 text-center text-gray-400">
                <Package className="w-12 h-12 mx-auto mb-2" />
                <p>لا توجد أوامر شراء مسجّلة حتى الآن</p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="px-6 py-3 text-right text-gray-700">الحالة</th>
                      <th className="px-6 py-3 text-right text-gray-700">العدد</th>
                      <th className="px-6 py-3 text-right text-gray-700">النسبة</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {Object.entries(snapshot.poStatusCounts).map(([status, count]) => {
                      const pct =
                        snapshot.totalPurchaseOrders === 0
                          ? 0
                          : (count / snapshot.totalPurchaseOrders) * 100;
                      return (
                        <tr key={status} className="hover:bg-gray-50 transition-colors">
                          <td className="px-6 py-4 font-medium text-gray-900">{status}</td>
                          <td className="px-6 py-4 text-gray-600">{count}</td>
                          <td className="px-6 py-4">
                            <div className="flex items-center gap-2">
                              <div className="h-2 w-40 bg-gray-200 rounded-full overflow-hidden">
                                <div
                                  className="h-full bg-blue-500 rounded-full"
                                  style={{ width: `${pct}%` }}
                                />
                              </div>
                              <span className="text-sm text-gray-700 font-medium">
                                {pct.toFixed(1)}%
                              </span>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Warehouse requests summary */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-lg">
              <div className="flex items-center gap-3 mb-4">
                <div className="p-3 bg-yellow-100 rounded-xl">
                  <Clock className="w-6 h-6 text-yellow-600" />
                </div>
                <div>
                  <div className="text-sm text-gray-600">طلبات المستودع المعلّقة</div>
                  <div className="text-2xl font-bold text-gray-900">
                    {snapshot.pendingWarehouseRequests}
                  </div>
                </div>
              </div>
              <p className="text-sm text-gray-600">
                من أصل {snapshot.totalWarehouseRequests} طلب مستودع إجمالاً.
              </p>
            </div>

            <div className="bg-gray-50 border border-gray-200 rounded-2xl p-6 text-center flex flex-col items-center justify-center">
              <Info className="w-8 h-8 text-gray-400 mb-2" />
              <p className="text-gray-700 font-medium mb-1">
                الاتجاهات الشهرية قريبًا
              </p>
              <p className="text-sm text-gray-500">
                سيتم عرض الرسوم البيانية الزمنية عند إضافة خدمة التحليلات.
              </p>
            </div>
          </div>
        </>
      ) : null}
    </div>
  );
}

function SummaryCard({
  icon,
  iconBg,
  label,
  value,
  hint,
}: {
  icon: React.ReactNode;
  iconBg: string;
  label: string;
  value: string;
  hint?: string;
}) {
  return (
    <div className="bg-white rounded-2xl p-6 shadow-lg">
      <div className="flex items-center gap-3 mb-3">
        <div className={`p-3 rounded-xl ${iconBg}`}>{icon}</div>
        <div>
          <div className="text-sm text-gray-600">{label}</div>
          <div className="text-2xl font-bold text-gray-900">{value}</div>
        </div>
      </div>
      {hint && <p className="text-xs text-gray-500">{hint}</p>}
    </div>
  );
}
