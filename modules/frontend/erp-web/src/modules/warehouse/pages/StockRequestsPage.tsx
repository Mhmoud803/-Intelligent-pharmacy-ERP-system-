import { useState, useEffect, useCallback } from 'react';
import {
  ListChecks,
  Loader2,
  AlertCircle,
  RefreshCw,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  nodesApi,
  type StockRequestResponse,
} from '../api/warehouseApi';

const STATUS_CONFIG: Record<string, { label: string; style: string }> = {
  PENDING:    { label: 'قيد المعالجة',           style: 'bg-yellow-100 text-yellow-800' },
  FULFILLED:  { label: 'تم التوريد من المستودع', style: 'bg-green-100 text-green-800' },
  REDIRECTED: { label: 'تم التحويل من فرع آخر', style: 'bg-blue-100 text-blue-800' },
  ESCALATED:  { label: 'تم رفع طلب شراء',       style: 'bg-red-100 text-red-800' },
};

function formatDate(iso: string | null): string {
  if (!iso) return '—';
  try {
    return new Intl.DateTimeFormat('ar-EG', {
      year: 'numeric', month: 'short', day: 'numeric',
      hour: '2-digit', minute: '2-digit',
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export default function StockRequestsPage() {
  const [requests, setRequests] = useState<StockRequestResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState('');

  const fetchRequests = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await nodesApi.getRequests();
      setRequests(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { fetchRequests(); }, [fetchRequests]);

  const filtered = statusFilter
    ? requests.filter(r => r.status === statusFilter)
    : requests;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">طلبات تعبئة المخزون</h1>
          <p className="text-gray-500 mt-1">متابعة طلبات الفروع وحالة التوريد</p>
        </div>
        <button
          onClick={fetchRequests}
          className="flex items-center gap-2 text-gray-600 hover:text-gray-800 px-4 py-2.5 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          تحديث
        </button>
      </div>

      {/* Summary */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { key: '', label: 'الإجمالي', count: requests.length, color: 'bg-gray-50 text-gray-700 border-gray-200' },
          { key: 'FULFILLED', label: 'تم التوريد', count: requests.filter(r => r.status === 'FULFILLED').length, color: 'bg-green-50 text-green-700 border-green-200' },
          { key: 'REDIRECTED', label: 'تحويل من فرع', count: requests.filter(r => r.status === 'REDIRECTED').length, color: 'bg-blue-50 text-blue-700 border-blue-200' },
          { key: 'ESCALATED', label: 'طلب شراء', count: requests.filter(r => r.status === 'ESCALATED').length, color: 'bg-red-50 text-red-700 border-red-200' },
        ].map((card) => (
          <button
            key={card.key}
            onClick={() => setStatusFilter(card.key === statusFilter ? '' : card.key)}
            className={`${card.color} rounded-xl p-4 border text-right transition-all ${card.key === statusFilter ? 'ring-2 ring-amber-400' : ''}`}
          >
            <p className="text-sm font-medium">{card.label}</p>
            <p className="text-2xl font-bold mt-1">{card.count}</p>
          </button>
        ))}
      </div>

      {/* Filter */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4">
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="border border-gray-300 rounded-lg px-4 py-2 text-gray-700 focus:outline-none focus:ring-2 focus:ring-amber-500"
        >
          <option value="">كل الحالات</option>
          <option value="PENDING">قيد المعالجة</option>
          <option value="FULFILLED">تم التوريد من المستودع</option>
          <option value="REDIRECTED">تم التحويل من فرع آخر</option>
          <option value="ESCALATED">تم رفع طلب شراء</option>
        </select>
      </div>

      {/* Table */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Loader2 className="w-10 h-10 animate-spin mb-3" />
            <p className="text-lg">جاري التحميل...</p>
          </div>
        ) : error ? (
          <div className="flex flex-col items-center justify-center py-16 text-red-500">
            <AlertCircle className="w-10 h-10 mb-3" />
            <p className="text-lg font-medium">حدث خطأ</p>
            <p className="text-sm mt-1">{error}</p>
            <button onClick={fetchRequests} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700">
              إعادة المحاولة
            </button>
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <ListChecks className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد طلبات</p>
            <p className="text-sm mt-1">{statusFilter ? 'لا توجد طلبات بهذه الحالة' : 'لم يتم رفع أي طلبات بعد'}</p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم الطلب</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الفرع</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">المنتج</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الكمية</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الحالة</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">المصدر</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">التاريخ</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filtered.map((req) => {
                const cfg = STATUS_CONFIG[req.status] || { label: req.status, style: 'bg-gray-100 text-gray-600' };
                return (
                  <tr key={req.id} className="hover:bg-gray-50 transition-colors">
                    <td className="px-6 py-4 text-sm font-medium text-gray-900">SR-{req.id}</td>
                    <td className="px-6 py-4 text-sm text-gray-600">{req.nodeName}</td>
                    <td className="px-6 py-4 text-sm font-medium text-gray-900">{req.productName}</td>
                    <td className="px-6 py-4 text-sm font-semibold text-gray-900">{req.requestedQuantity}</td>
                    <td className="px-6 py-4">
                      <span className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium ${cfg.style}`}>
                        {cfg.label}
                      </span>
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-500 max-w-[200px] truncate">{req.sourceDescription || '—'}</td>
                    <td className="px-6 py-4 text-sm text-gray-500">{formatDate(req.createdAt)}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
