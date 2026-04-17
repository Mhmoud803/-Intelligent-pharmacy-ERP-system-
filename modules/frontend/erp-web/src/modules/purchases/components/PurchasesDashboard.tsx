import { useEffect, useState } from 'react';
import {
  TrendingUp,
  ShoppingCart,
  ArrowLeft,
  Warehouse,
  FileText,
  DollarSign,
  Loader2,
  Info,
  Inbox,
} from 'lucide-react';
import {
  PieChart,
  Pie,
  Cell,
  Tooltip,
  ResponsiveContainer,
} from 'recharts';
import {
  supplierAPI,
  rfqAPI,
  purchaseOrderAPI,
  warehouseRequestAPI,
  type WarehouseRequest,
  type PO,
  type RFQ,
} from '../services/api';

interface PurchasesDashboardProps {
  setActivePage?: (page: string) => void;
}

const STATUS_LABELS: Record<WarehouseRequest['status'], string> = {
  pending: 'في الانتظار',
  approved: 'موافق عليه',
  rejected: 'مرفوض',
  processing: 'قيد المعالجة',
};

const STATUS_COLORS: Record<WarehouseRequest['status'], string> = {
  pending: '#f59e0b',
  approved: '#10b981',
  processing: '#3b82f6',
  rejected: '#ef4444',
};

function getStatusPillClasses(status: WarehouseRequest['status']): string {
  switch (status) {
    case 'pending':
      return 'bg-yellow-100 text-yellow-800';
    case 'processing':
      return 'bg-blue-100 text-blue-800';
    case 'approved':
      return 'bg-green-100 text-green-800';
    case 'rejected':
      return 'bg-red-100 text-red-800';
    default:
      return 'bg-gray-100 text-gray-800';
  }
}

function getPriorityPillClasses(priority: string): string {
  switch (priority) {
    case 'عالي':
    case 'HIGH':
    case 'high':
      return 'text-red-600 bg-red-50';
    case 'متوسط':
    case 'MEDIUM':
    case 'medium':
      return 'text-yellow-600 bg-yellow-50';
    default:
      return 'text-gray-600 bg-gray-50';
  }
}

export function PurchasesDashboard({ setActivePage }: PurchasesDashboardProps) {
  const [loading, setLoading] = useState(true);
  const [suppliersCount, setSuppliersCount] = useState(0);
  const [rfqsCount, setRfqsCount] = useState(0);
  const [activeRFQsCount, setActiveRFQsCount] = useState(0);
  const [purchaseOrdersCount, setPurchaseOrdersCount] = useState(0);
  const [totalPOValue, setTotalPOValue] = useState(0);
  const [requests, setRequests] = useState<WarehouseRequest[]>([]);
  const [selectedRequest, setSelectedRequest] =
    useState<WarehouseRequest | null>(null);

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const fetchDashboardData = async () => {
    try {
      setLoading(true);
      const [suppliers, rfqs, pos, warehouseRequests] = await Promise.all([
        supplierAPI.getAll().catch(() => []),
        rfqAPI.getAll().catch(() => [] as RFQ[]),
        purchaseOrderAPI.getAll().catch(() => [] as PO[]),
        warehouseRequestAPI.getAll().catch(() => [] as WarehouseRequest[]),
      ]);

      setSuppliersCount(suppliers.length);
      setRfqsCount(rfqs.length);
      setActiveRFQsCount(
        rfqs.filter(
          (r) =>
            r.status === 'PENDING_APPROVAL' ||
            r.status === 'QUOTED' ||
            r.status === 'DRAFT'
        ).length
      );
      setPurchaseOrdersCount(pos.length);
      setTotalPOValue(
        pos.reduce(
          (acc, po) => acc + (po.grandTotal ?? po.totalAmount ?? 0),
          0
        )
      );
      setRequests(warehouseRequests);
    } catch (error) {
      console.error('Error fetching dashboard data:', error);
    } finally {
      setLoading(false);
    }
  };

  const kpis = [
    {
      title: 'إجمالي الموردين',
      value: loading ? '...' : suppliersCount.toString(),
      color: 'from-blue-500 to-blue-600',
      icon: Warehouse,
      page: 'suppliers',
    },
    {
      title: 'عروض الأسعار النشطة',
      value: loading ? '...' : activeRFQsCount.toString(),
      color: 'from-yellow-500 to-yellow-600',
      icon: FileText,
      page: 'quotations',
    },
    {
      title: 'أوامر الشراء',
      value: loading ? '...' : purchaseOrdersCount.toString(),
      color: 'from-green-500 to-green-600',
      icon: ShoppingCart,
      page: 'purchase-orders',
    },
    {
      title: 'إجمالي طلبات RFQ',
      value: loading ? '...' : rfqsCount.toString(),
      color: 'from-purple-500 to-purple-600',
      icon: DollarSign,
      page: 'quotations',
    },
    {
      title: 'قيمة أوامر الشراء',
      value: loading
        ? '...'
        : `${Math.round(totalPOValue).toLocaleString()} ج.م`,
      color: 'from-teal-500 to-teal-600',
      icon: TrendingUp,
      page: 'purchase-orders',
    },
  ];

  // Build status distribution from real warehouse requests
  const statusCounts = requests.reduce<Record<WarehouseRequest['status'], number>>(
    (acc, r) => {
      acc[r.status] = (acc[r.status] ?? 0) + 1;
      return acc;
    },
    { pending: 0, processing: 0, approved: 0, rejected: 0 }
  );

  const statusData = (
    Object.keys(statusCounts) as Array<WarehouseRequest['status']>
  )
    .filter((key) => statusCounts[key] > 0)
    .map((key) => ({
      name: STATUS_LABELS[key],
      value: statusCounts[key],
      color: STATUS_COLORS[key],
    }));

  const recentRequests = requests.slice(0, 5);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">لوحة تحكم المشتريات</h1>
        <p className="text-gray-600">نظرة شاملة على عمليات المشتريات وسلسلة الإمداد</p>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-6">
        {kpis.map((kpi, index) => {
          const Icon = kpi.icon;
          return (
            <button
              key={index}
              onClick={() => setActivePage && setActivePage(kpi.page)}
              className={`bg-gradient-to-br ${kpi.color} rounded-2xl p-6 shadow-lg hover:shadow-2xl hover:scale-105 transition-all duration-300 cursor-pointer text-right group relative overflow-hidden`}
            >
              <div className="absolute inset-0 bg-white opacity-0 group-hover:opacity-10 transition-opacity duration-300"></div>
              <div className="relative">
                <div className="flex items-start justify-between mb-4">
                  <div
                    className={`p-3 bg-gradient-to-br ${kpi.color} rounded-xl shadow-lg group-hover:scale-110 transition-transform duration-300`}
                  >
                    <Icon className="w-6 h-6 text-white" />
                  </div>
                  <ArrowLeft className="w-5 h-5 text-gray-400 group-hover:text-blue-600 group-hover:translate-x-1 transition-all duration-300" />
                </div>
                <div className="text-3xl font-bold text-gray-900 mb-1">{kpi.value}</div>
                <div className="text-sm text-gray-600 group-hover:text-gray-800 transition-colors">
                  {kpi.title}
                </div>
              </div>
            </button>
          );
        })}
      </div>

      {/* Real Status Distribution + Info */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">نشاط المشتريات الحالي</h3>
          {loading ? (
            <div className="flex items-center justify-center py-16">
              <Loader2 className="w-8 h-8 animate-spin text-gray-400" />
            </div>
          ) : (
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              <StatTile
                label="طلبات مستودع معلقة"
                value={statusCounts.pending}
                accent="text-yellow-600"
              />
              <StatTile
                label="قيد المعالجة"
                value={statusCounts.processing}
                accent="text-blue-600"
              />
              <StatTile
                label="موافق عليها"
                value={statusCounts.approved}
                accent="text-green-600"
              />
              <StatTile
                label="مرفوضة"
                value={statusCounts.rejected}
                accent="text-red-600"
              />
            </div>
          )}
          <div className="mt-6 bg-blue-50 border border-blue-200 rounded-lg p-3 flex items-start gap-2">
            <Info className="w-4 h-4 text-blue-600 mt-0.5 flex-shrink-0" />
            <p className="text-xs text-blue-800">
              الأرقام أعلاه مستخرجة مباشرة من قاعدة البيانات (
              <code>/api/warehouse-requests</code>، <code>/api/purchase-orders</code>،
              <code>/api/rfq</code>، <code>/api/suppliers</code>).
            </p>
          </div>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">توزيع حالات طلبات المستودع</h3>
          {loading ? (
            <div className="flex items-center justify-center h-[300px]">
              <Loader2 className="w-8 h-8 animate-spin text-gray-400" />
            </div>
          ) : statusData.length === 0 ? (
            <div className="flex flex-col items-center justify-center h-[300px] text-gray-400">
              <Inbox className="w-12 h-12 mb-2" />
              <p className="text-sm">لا توجد طلبات مستودع بعد</p>
            </div>
          ) : (
            <>
              <ResponsiveContainer width="100%" height={260}>
                <PieChart>
                  <Pie
                    data={statusData}
                    cx="50%"
                    cy="50%"
                    innerRadius={60}
                    outerRadius={100}
                    paddingAngle={5}
                    dataKey="value"
                  >
                    {statusData.map((entry, index) => (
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
                  />
                </PieChart>
              </ResponsiveContainer>
              <div className="mt-4 space-y-2">
                {statusData.map((item, index) => (
                  <div key={index} className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div
                        className="w-3 h-3 rounded-full"
                        style={{ backgroundColor: item.color }}
                      />
                      <span className="text-sm text-gray-600">{item.name}</span>
                    </div>
                    <span className="text-sm font-medium text-gray-900">
                      {item.value}
                    </span>
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>

      {/* Recent Requests Table */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200 flex items-center justify-between">
          <h3 className="text-gray-900">طلبات المستودع الأخيرة</h3>
          {!loading && requests.length > recentRequests.length && (
            <button
              onClick={() => setActivePage && setActivePage('warehouse-requests')}
              className="text-sm text-blue-600 hover:text-blue-700 hover:underline font-medium"
            >
              عرض الكل ←
            </button>
          )}
        </div>

        {loading ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Loader2 className="w-8 h-8 animate-spin mb-2" />
            <p className="text-sm">جاري التحميل...</p>
          </div>
        ) : recentRequests.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Inbox className="w-12 h-12 mb-2" />
            <p className="text-lg font-medium">لا توجد طلبات مستودع بعد</p>
            <p className="text-sm">سيتم عرض الطلبات هنا بمجرد إنشائها.</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-gray-50">
                <tr>
                  <th className="px-6 py-3 text-right text-gray-700">رقم الطلب</th>
                  <th className="px-6 py-3 text-right text-gray-700">الفرع</th>
                  <th className="px-6 py-3 text-right text-gray-700">عدد الأصناف</th>
                  <th className="px-6 py-3 text-right text-gray-700">الأولوية</th>
                  <th className="px-6 py-3 text-right text-gray-700">التاريخ</th>
                  <th className="px-6 py-3 text-right text-gray-700">الحالة</th>
                  <th className="px-6 py-3 text-right text-gray-700">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {recentRequests.map((request) => (
                  <tr
                    key={request.id}
                    className="hover:bg-gray-50 transition-colors"
                  >
                    <td className="px-6 py-4 font-medium text-gray-900">
                      #{request.id}
                    </td>
                    <td className="px-6 py-4 text-gray-600">{request.branch}</td>
                    <td className="px-6 py-4 text-gray-600">
                      {request.totalItems}
                    </td>
                    <td className="px-6 py-4">
                      <span
                        className={`inline-flex px-3 py-1 rounded-full text-xs ${getPriorityPillClasses(
                          request.priority
                        )}`}
                      >
                        {request.priority || '—'}
                      </span>
                    </td>
                    <td className="px-6 py-4 text-gray-600">
                      {request.requestDate}
                    </td>
                    <td className="px-6 py-4">
                      <span
                        className={`inline-flex px-3 py-1 rounded-full text-xs ${getStatusPillClasses(
                          request.status
                        )}`}
                      >
                        {STATUS_LABELS[request.status] ?? request.status}
                      </span>
                    </td>
                    <td className="px-6 py-4">
                      <button
                        onClick={() => setSelectedRequest(request)}
                        className="text-blue-600 hover:text-blue-700 hover:underline text-sm font-medium transition-colors"
                      >
                        عرض التفاصيل
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Detail Modal */}
      {selectedRequest && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between">
              <div>
                <h2 className="text-gray-900 mb-1">تفاصيل طلب المستودع</h2>
                <p className="text-gray-600">#{selectedRequest.id}</p>
              </div>
              <button
                onClick={() => setSelectedRequest(null)}
                className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 transition-colors"
              >
                ×
              </button>
            </div>
            <div className="p-6 space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <DetailCell label="الفرع" value={selectedRequest.branch} sub={selectedRequest.location} />
                <DetailCell
                  label="مقدم الطلب"
                  value={selectedRequest.requestedBy}
                  sub={selectedRequest.requestDate}
                />
                <DetailCell
                  label="عدد الأصناف"
                  value={String(selectedRequest.totalItems)}
                />
                <DetailCell
                  label="القيمة الإجمالية"
                  value={selectedRequest.totalValue}
                />
                <DetailCell
                  label="الأولوية"
                  value={selectedRequest.priority || '—'}
                />
                <DetailCell
                  label="الحالة"
                  value={STATUS_LABELS[selectedRequest.status] ?? selectedRequest.status}
                />
                {selectedRequest.productName && (
                  <DetailCell
                    label="المنتج"
                    value={selectedRequest.productName}
                    sub={selectedRequest.productSku}
                  />
                )}
                {selectedRequest.supplierName && (
                  <DetailCell
                    label="المورد المقترح"
                    value={selectedRequest.supplierName}
                  />
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function StatTile({
  label,
  value,
  accent,
}: {
  label: string;
  value: number;
  accent: string;
}) {
  return (
    <div className="bg-gray-50 rounded-xl p-4">
      <div className="text-xs text-gray-600 mb-1">{label}</div>
      <div className={`text-2xl font-bold ${accent}`}>{value}</div>
    </div>
  );
}

function DetailCell({
  label,
  value,
  sub,
}: {
  label: string;
  value: string;
  sub?: string;
}) {
  return (
    <div className="bg-gray-50 rounded-lg p-4">
      <div className="text-sm text-gray-600 mb-1">{label}</div>
      <div className="font-medium text-gray-900">{value}</div>
      {sub && <div className="text-sm text-gray-500">{sub}</div>}
    </div>
  );
}

export default PurchasesDashboard;
