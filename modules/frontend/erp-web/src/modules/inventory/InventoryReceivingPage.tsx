import React, { useEffect, useState, useCallback } from 'react';
import { PackageOpen, CheckCircle, XCircle, Loader2, AlertCircle, RefreshCw } from 'lucide-react';
import { toast } from 'sonner';
import { transfersApi, StockTransfer } from './lib/api/transfers';
import { useAuth } from '../auth/AuthContext';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export const InventoryReceivingPage: React.FC = () => {
  const [transfers, setTransfers] = useState<StockTransfer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionLoading, setActionLoading] = useState<string | null>(null);

  const { locationId } = useAuth();

  const fetchTransfers = useCallback(async () => {
    if (!locationId) {
      setLoading(false);
      setError("لم يتم تحديد فرع أو مستودع للمستخدم الحالي");
      return;
    }
    try {
      setLoading(true);
      setError(null);
      const data = await transfersApi.fetchIncomingTransfers(locationId);
      setTransfers(data || []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, [locationId]);

  useEffect(() => {
    fetchTransfers();
  }, [fetchTransfers]);

  const handleAccept = async (id: string) => {
    try {
      setActionLoading(id);
      await transfersApi.acceptTransfer(id);
      setTransfers((prev) => prev.filter((t) => t.id !== id));
      toast.success('تم استلام البضاعة وتحديث الرصيد بنجاح');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  const handleDeny = async (id: string) => {
    try {
      setActionLoading(id);
      await transfersApi.denyTransfer(id);
      setTransfers((prev) => prev.filter((t) => t.id !== id));
      toast.warning('تم رفض الشحنة وإعادتها للمخزن');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  return (
    <div className="space-y-6" dir="rtl">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <PackageOpen className="h-7 w-7 text-amber-600" />
            استلام البضاعة (الوارد)
          </h1>
          <p className="text-gray-500 mt-1">متابعة واستلام الشحنات الواردة من المستودع الرئيسي</p>
        </div>
        <button
          onClick={fetchTransfers}
          className="flex items-center gap-2 text-gray-600 hover:text-gray-800 px-4 py-2.5 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          تحديث
        </button>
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
            <button onClick={fetchTransfers} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors">
              إعادة المحاولة
            </button>
          </div>
        ) : transfers.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <PackageOpen className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد شحنات</p>
            <p className="text-sm mt-1">لا توجد شحنات واردة قيد الانتظار حالياً</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-right">
              <thead className="bg-gray-50 border-b border-gray-200">
                <tr>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">رقم التحويل</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">كود المنتج/الاسم</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الفرع/المخزن</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الكمية</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">التاريخ</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600 text-center">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {transfers.map((transfer) => {
                  const isLoading = actionLoading === transfer.id;
                  return (
                    <tr key={transfer.id} className="hover:bg-gray-50 transition-colors">
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">TR-{transfer.id}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">
                        {transfer.productName || `Product #${transfer.productId}`}
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-700">
                        {transfer.sourceWarehouseId ? `مستودع #${transfer.sourceWarehouseId}` : 'المستودع الرئيسي'}
                      </td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">
                        {transfer.transferredQty || (transfer as any).quantityTransferred} <span className="text-gray-500 font-normal">وحدة</span>
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-700">{transfer.transferDate}</td>
                      <td className="px-6 py-4 text-center">
                        <div className="flex items-center justify-center gap-2">
                          <button
                            onClick={() => handleAccept(transfer.id)}
                            disabled={isLoading}
                            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                              isLoading
                                ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                : 'bg-green-600 hover:bg-green-700 text-white shadow-sm'
                            }`}
                          >
                            {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <CheckCircle className="w-4 h-4" />}
                            استلام
                          </button>
                          <button
                            onClick={() => handleDeny(transfer.id)}
                            disabled={isLoading}
                            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                              isLoading
                                ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                : 'bg-red-600 hover:bg-red-700 text-white shadow-sm'
                            }`}
                          >
                            {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <XCircle className="w-4 h-4" />}
                            رفض
                          </button>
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
    </div>
  );
};
