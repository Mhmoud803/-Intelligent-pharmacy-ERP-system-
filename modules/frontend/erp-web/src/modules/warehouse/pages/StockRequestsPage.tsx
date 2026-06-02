import { useState, useEffect, useCallback } from 'react';
import {
  ListChecks,
  Loader2,
  AlertCircle,
  RefreshCw,
  CheckCircle,
  ShoppingCart,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  nodesApi,
  type InventoryWarehouseRequest,
} from '../api/warehouseApi';
import { useAuth } from '../../auth/AuthContext';

const MAIN_WAREHOUSE_LOCATION_ID = '11111111-1111-1111-1111-111111111111';

const STATUS_CONFIG: Record<string, { label: string; style: string }> = {
  PENDING:    { label: 'قيد المعالجة',           style: 'bg-yellow-100 text-yellow-800' },
  FULFILLED:  { label: 'تم التوريد من المستودع', style: 'bg-green-100 text-green-800' },
  REDIRECTED: { label: 'تم التحويل من فرع آخر', style: 'bg-blue-100 text-blue-800' },
  ESCALATED:  { label: 'تم رفع طلب شراء',       style: 'bg-red-100 text-red-800' },
  REQUESTED_FROM_PURCHASES: { label: 'مطلوب من المشتريات', style: 'bg-orange-100 text-orange-800' },
  PENDING_PURCHASE: { label: 'قيد الشراء', style: 'bg-orange-100 text-orange-800' },
};

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export default function StockRequestsPage() {
  const [requests, setRequests] = useState<InventoryWarehouseRequest[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState('PENDING'); // Default to PENDING to help clerk focus
  const [actionLoading, setActionLoading] = useState<Record<number, boolean>>({});

  const { locationId } = useAuth();

  const fetchData = useCallback(async () => {
    if (!locationId) return;
    try {
      setLoading(true);
      setError(null);
      const reqData = await nodesApi.fetchIncomingRequests(locationId);
      setRequests(Array.isArray(reqData) ? reqData : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { if (locationId) fetchData(); }, [fetchData, locationId]);

  const handleFulfill = async (id: number) => {
    try {
      setActionLoading(prev => ({ ...prev, [id]: true }));
      await nodesApi.fulfillRequest(id);
      toast.success('تمت الموافقة وتوريد الكمية من المخزون بنجاح');
      // Update local state to remove from PENDING or update status
      setRequests(prev => prev.map(r => r.id === id ? { ...r, status: 'FULFILLED' } : r));
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(prev => ({ ...prev, [id]: false }));
    }
  };

  const handleForwardRequest = async (req: InventoryWarehouseRequest) => {
    try {
      setActionLoading(prev => ({ ...prev, [req.id]: true }));
      await nodesApi.forwardRequest(req.id);
      toast.success('تم تحويل الطلب إلى المستودع الرئيسي بنجاح');
      // Update local state to PENDING_PURCHASE so it appears in the 'محول للرئيسي' tab
      setRequests(prev => prev.map(r => r.id === req.id ? { ...r, status: 'PENDING_PURCHASE' } : r));
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(prev => ({ ...prev, [req.id]: false }));
    }
  };

  const handleEscalateToPurchases = async (req: InventoryWarehouseRequest) => {
    try {
      setActionLoading(prev => ({ ...prev, [req.id]: true }));
      await nodesApi.escalateToPurchases(req.id);
      toast.success('تم رفع طلب شراء للمشتريات بنجاح');
      setRequests(prev => prev.map(r => r.id === req.id ? { ...r, status: 'PENDING_PURCHASE' } : r));
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(prev => ({ ...prev, [req.id]: false }));
    }
  };

  const filtered = statusFilter
    ? requests.filter(r => r.status === statusFilter)
    : requests;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">طلبات تعبئة المخزون</h1>
          <p className="text-gray-500 mt-1">متابعة وإدارة طلبات الفروع الواردة للمستودع الرئيسي</p>
        </div>
        <button
          onClick={fetchData}
          className="flex items-center gap-2 text-gray-600 hover:text-gray-800 px-4 py-2.5 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          تحديث
        </button>
      </div>

      {/* Filter */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4 flex gap-4 overflow-x-auto">
        <button 
          onClick={() => setStatusFilter('')} 
          className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors ${!statusFilter ? 'bg-amber-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'}`}
        >
          كل الطلبات
        </button>
        <button 
          onClick={() => setStatusFilter('PENDING')} 
          className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors ${statusFilter === 'PENDING' ? 'bg-amber-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'}`}
        >
          قيد المعالجة (الجديدة)
        </button>
        <button 
          onClick={() => setStatusFilter('FULFILLED')} 
          className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors ${statusFilter === 'FULFILLED' ? 'bg-amber-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'}`}
        >
          تم التوريد
        </button>
        {locationId !== MAIN_WAREHOUSE_LOCATION_ID ? (
          <button 
            onClick={() => setStatusFilter('PENDING_PURCHASE')} 
            className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors ${statusFilter === 'PENDING_PURCHASE' ? 'bg-amber-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'}`}
          >
            محول للرئيسي
          </button>
        ) : (
          <button 
            onClick={() => setStatusFilter('PENDING_PURCHASE')} 
            className={`px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors ${statusFilter === 'PENDING_PURCHASE' ? 'bg-amber-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'}`}
          >
            محول للمشتريات
          </button>
        )}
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
            <button onClick={fetchData} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors">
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
          <div className="overflow-x-auto">
            <table className="w-full text-right">
              <thead className="bg-gray-50 border-b border-gray-200">
                <tr>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">رقم الطلب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الفرع الطالب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">المنتج</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الكمية المطلوبة</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">المخزون الحالي</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الحالة</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600 text-center">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filtered.map((req) => {
                  const cfg = STATUS_CONFIG[req.status] || { label: req.status, style: 'bg-gray-100 text-gray-600' };
                  const stock = req.currentWarehouseStock || 0;
                  const isInsufficient = stock < req.requestedQty;
                  const isLoading = actionLoading[req.id];
                  
                  return (
                    <tr key={req.id} className={`hover:bg-gray-50 transition-colors ${isInsufficient && req.status === 'PENDING' ? 'bg-red-50/20' : ''}`}>
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">SR-{req.id}</td>
                      <td className="px-6 py-4 text-sm text-gray-700">{req.locationName || req.nodeName || '—'}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">{req.productName}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">{req.requestedQty}</td>
                      <td className="px-6 py-4">
                        <span className={`text-sm font-bold px-2.5 py-1 rounded-md ${isInsufficient ? 'bg-red-100 text-red-700 border border-red-200' : 'bg-green-100 text-green-700 border border-green-200'}`}>
                          {stock}
                        </span>
                      </td>
                      <td className="px-6 py-4">
                        <span className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium ${cfg.style}`}>
                          {cfg.label}
                        </span>
                      </td>
                      <td className="px-6 py-4 text-center">
                        {['PENDING', 'PENDING_PURCHASE'].includes(req.status) ? (
                          <div className="flex items-center justify-center gap-2">
                            <button
                              onClick={() => handleFulfill(req.id)}
                              disabled={isInsufficient || isLoading}
                              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                                isInsufficient || isLoading
                                  ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                  : 'bg-green-600 hover:bg-green-700 text-white shadow-sm'
                              }`}
                            >
                              {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <CheckCircle className="w-4 h-4" />}
                              توريد من المخزون
                            </button>

                            {req.status === 'PENDING' && (
                              locationId !== MAIN_WAREHOUSE_LOCATION_ID ? (
                                <button
                                  onClick={() => handleForwardRequest(req)}
                                  disabled={!isInsufficient || isLoading}
                                  className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                                    !isInsufficient || isLoading
                                      ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                      : 'bg-orange-600 hover:bg-orange-700 text-white shadow-sm'
                                  }`}
                                >
                                  {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <ShoppingCart className="w-4 h-4" />}
                                  تحويل للرئيسي
                                </button>
                              ) : (
                                <button
                                  onClick={() => handleEscalateToPurchases(req)}
                                  disabled={!isInsufficient || isLoading}
                                  className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                                    !isInsufficient || isLoading
                                      ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                      : 'bg-red-600 hover:bg-red-700 text-white shadow-sm'
                                  }`}
                                >
                                  {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <ShoppingCart className="w-4 h-4" />}
                                  طلب شراء
                                </button>
                              )
                            )}
                          </div>
                        ) : (
                          <span className="text-sm text-gray-400">لا يوجد إجراء</span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
