import React, { useEffect, useState, useCallback } from 'react';
import { 
  ClipboardCheck, 
  Loader2, 
  AlertCircle, 
  CheckCircle, 
  XCircle, 
  RefreshCw,
  Package,
  X
} from 'lucide-react';
import { toast } from 'sonner';
import { warehousePurchasesApi, WarehousePurchaseOrderDTO } from '../api/warehouseApi';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—';
  try {
    return new Intl.DateTimeFormat('ar-EG', {
      year: 'numeric', month: 'short', day: 'numeric'
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

export default function ReceiptsPage() {
  const [purchaseOrders, setPurchaseOrders] = useState<WarehousePurchaseOrderDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  const [actionLoading, setActionLoading] = useState<number | null>(null);
  
  // Modal State
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [selectedPO, setSelectedPO] = useState<WarehousePurchaseOrderDTO | null>(null);
  const [rejectionReason, setRejectionReason] = useState('');
  const [rejecting, setRejecting] = useState(false);

  const fetchPOs = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await warehousePurchasesApi.getIncoming();
      setPurchaseOrders(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchPOs();
  }, [fetchPOs]);

  const handleAccept = async (po: WarehousePurchaseOrderDTO) => {
    try {
      setActionLoading(po.id);
      await warehousePurchasesApi.receive(po.id);
      setPurchaseOrders((prev) => prev.filter((item) => item.id !== po.id));
      toast.success('تم استلام البضاعة وتحديث رصيد المخزن بنجاح');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  const openRejectModal = (po: WarehousePurchaseOrderDTO) => {
    setSelectedPO(po);
    setRejectionReason('');
    setRejectModalOpen(true);
  };

  const handleConfirmReject = async () => {
    if (!selectedPO) return;
    if (!rejectionReason.trim()) {
      toast.error('الرجاء إدخال سبب الرفض');
      return;
    }

    try {
      setRejecting(true);
      await warehousePurchasesApi.reject(selectedPO.id, rejectionReason);
      setPurchaseOrders((prev) => prev.filter((item) => item.id !== selectedPO.id));
      toast.warning('تم رفض استلام الشحنة وتسجيل السبب');
      setRejectModalOpen(false);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setRejecting(false);
    }
  };

  return (
    <div className="space-y-6" dir="rtl">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <ClipboardCheck className="h-7 w-7 text-amber-600" />
            استلام أوامر الشراء
          </h1>
          <p className="text-gray-500 mt-1">مراجعة البضائع الواردة من الموردين وقبولها أو رفضها</p>
        </div>
        <button
          onClick={fetchPOs}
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
            <button onClick={fetchPOs} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors">
              إعادة المحاولة
            </button>
          </div>
        ) : purchaseOrders.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Package className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد أوامر شراء قيد الانتظار</p>
            <p className="text-sm mt-1">لا توجد بضائع واردة جاهزة للاستلام حالياً</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-right">
              <thead className="bg-gray-50 border-b border-gray-200">
                <tr>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">رقم أمر الشراء (PO)</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">المورد</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الصنف</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الكمية المطلوبة</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">تاريخ الطلب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600 text-center">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {purchaseOrders.map((po) => {
                  const isLoading = actionLoading === po.id;
                  return (
                    <tr key={po.id} className="hover:bg-gray-50 transition-colors">
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">PO-{po.id}</td>
                      <td className="px-6 py-4 text-sm text-gray-700">مورد #{po.supplierId}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">{po.productName}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">
                        {po.requestedQty} <span className="text-gray-500 font-normal">وحدة</span>
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-700">{formatDate(po.requestedDate)}</td>
                      <td className="px-6 py-4 text-center">
                        <div className="flex items-center justify-center gap-2">
                          <button
                            onClick={() => handleAccept(po)}
                            disabled={isLoading}
                            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                              isLoading
                                ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                : 'bg-green-600 hover:bg-green-700 text-white shadow-sm'
                            }`}
                          >
                            {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <CheckCircle className="w-4 h-4" />}
                            قبول واستلام
                          </button>
                          <button
                            onClick={() => openRejectModal(po)}
                            disabled={isLoading}
                            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                              isLoading
                                ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                : 'bg-red-600 hover:bg-red-700 text-white shadow-sm'
                            }`}
                          >
                            <XCircle className="w-4 h-4" />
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

      {/* Rejection Modal */}
      {rejectModalOpen && selectedPO && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" dir="rtl">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full overflow-hidden" onClick={(e) => e.stopPropagation()}>
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h2 className="text-xl font-semibold text-gray-900">رفض الشحنة (PO-{selectedPO.id})</h2>
              <button onClick={() => setRejectModalOpen(false)} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
                <X className="w-5 h-5 text-gray-500" />
              </button>
            </div>
            
            <div className="p-6 space-y-4">
              <p className="text-sm text-gray-600">
                أنت على وشك رفض استلام البضاعة للمنتج <strong>{selectedPO.productName}</strong>. لن يتم إضافة هذه الكمية إلى رصيد المخزن.
              </p>
              
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">سبب الرفض <span className="text-red-500">*</span></label>
                <select
                  value={rejectionReason}
                  onChange={(e) => setRejectionReason(e.target.value)}
                  className="w-full px-4 py-2.5 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 mb-3"
                >
                  <option value="">-- اختر سبب الرفض --</option>
                  <option value="تالف جزئياً أو كلياً">تالف جزئياً أو كلياً</option>
                  <option value="الكمية غير مطابقة">الكمية غير مطابقة لما تم طلبه</option>
                  <option value="تاريخ الصلاحية منتهي أو وشيك">تاريخ الصلاحية منتهي أو وشيك</option>
                  <option value="المنتج خطأ (غير مطابق للـ SKU)">المنتج خطأ (غير مطابق للـ SKU)</option>
                  <option value="أخرى">أخرى (يرجى التوضيح أدناه)</option>
                </select>
                
                {rejectionReason === 'أخرى' && (
                  <textarea
                    rows={3}
                    placeholder="اكتب سبب الرفض بالتفصيل هنا..."
                    onChange={(e) => setRejectionReason(e.target.value)}
                    className="w-full px-4 py-2.5 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
                  />
                )}
              </div>
            </div>

            <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3 bg-gray-50">
              <button
                onClick={() => setRejectModalOpen(false)}
                disabled={rejecting}
                className="px-4 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-100 transition-colors font-medium"
              >
                إلغاء
              </button>
              <button
                onClick={handleConfirmReject}
                disabled={rejecting || !rejectionReason.trim()}
                className="px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition-colors font-medium flex items-center gap-2 disabled:opacity-50"
              >
                {rejecting && <Loader2 className="w-4 h-4 animate-spin" />}
                تأكيد الرفض
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
