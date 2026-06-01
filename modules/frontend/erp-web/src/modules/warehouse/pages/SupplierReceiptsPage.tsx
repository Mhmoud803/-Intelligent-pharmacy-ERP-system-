import { useEffect, useState, useCallback } from 'react';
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
import { externalPOReceivingApi, PurchaseOrderDTO, warehousesApi, WarehouseResponse } from '../api/warehouseApi';
import { useAuth } from '../../auth/AuthContext';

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

export default function SupplierReceiptsPage() {
  useAuth();
  const [purchaseOrders, setPurchaseOrders] = useState<PurchaseOrderDTO[]>([]);
  const [warehouses, setWarehouses] = useState<WarehouseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  const [actionLoading, setActionLoading] = useState<number | null>(null);

  // Modal State for Acceptance/Damaged
  const [acceptModalOpen, setAcceptModalOpen] = useState(false);
  const [damageModalOpen, setDamageModalOpen] = useState(false);
  const [selectedPO, setSelectedPO] = useState<PurchaseOrderDTO | null>(null);
  const [selectedWarehouseId, setSelectedWarehouseId] = useState<string>('');
  
  // Batch details state
  const [expiryDate, setExpiryDate] = useState<string>('');
  const [productionDate, setProductionDate] = useState<string>('');
  const [batchNumber, setBatchNumber] = useState<string>('');
  
  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const [posData, whData] = await Promise.all([
        externalPOReceivingApi.getPOsReadyForReceiving(),
        warehousesApi.getAll()
      ]);
      setPurchaseOrders(Array.isArray(posData) ? posData : []);
      setWarehouses(Array.isArray(whData) ? whData : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  const openAcceptModal = (po: PurchaseOrderDTO) => {
    setSelectedPO(po);
    setSelectedWarehouseId('');
    setExpiryDate('');
    setProductionDate('');
    setBatchNumber('');
    setAcceptModalOpen(true);
  };

  const handleConfirmAccept = async () => {
    if (!selectedPO) return;
    if (!selectedWarehouseId) {
      toast.error('الرجاء تحديد المخزن لإضافة البضائع');
      return;
    }
    if (!expiryDate) {
      toast.error('تاريخ الصلاحية مطلوب');
      return;
    }
    
    // Find the locationId of the selected warehouse
    const warehouse = warehouses.find(w => w.id === Number(selectedWarehouseId));
    if (!warehouse || !warehouse.locationId) {
      toast.error('المخزن المحدد ليس له موقع مرتبط');
      return;
    }

    try {
      setActionLoading(selectedPO.poId);
      await externalPOReceivingApi.acceptPO(selectedPO.poId, {
        locationId: warehouse.locationId,
        expiryDate,
        productionDate: productionDate || undefined,
        batchNumber: batchNumber || undefined
      });
      setPurchaseOrders((prev) => prev.filter((item) => item.poId !== selectedPO?.poId));
      toast.success('تم استلام البضاعة من المورد وإضافتها للمخزن بنجاح');
      setAcceptModalOpen(false);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  const handleDecline = async (po: PurchaseOrderDTO) => {
    if (!window.confirm(`هل أنت متأكد من رفض استلام أوامر الشراء ${po.poNumber || po.poId}؟ سيتم إعادته للمورد.`)) {
      return;
    }
    
    try {
      setActionLoading(po.poId);
      await externalPOReceivingApi.declinePO(po.poId);
      setPurchaseOrders((prev) => prev.filter((item) => item.poId !== po.poId));
      toast.warning('تم رفض الشحنة وإعادتها للمورد');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  const openDamageModal = (po: PurchaseOrderDTO) => {
    setSelectedPO(po);
    setSelectedWarehouseId('');
    setExpiryDate('');
    setProductionDate('');
    setBatchNumber('');
    setDamageModalOpen(true);
  };

  const handleConfirmDamaged = async () => {
    if (!selectedPO) return;
    if (!selectedWarehouseId) {
      toast.error('الرجاء تحديد المخزن');
      return;
    }
    if (!expiryDate) {
      toast.error('تاريخ الصلاحية مطلوب');
      return;
    }
    
    const warehouse = warehouses.find(w => w.id === Number(selectedWarehouseId));
    if (!warehouse || !warehouse.locationId) {
      toast.error('المخزن المحدد ليس له موقع مرتبط');
      return;
    }

    try {
      setActionLoading(selectedPO.poId);
      await externalPOReceivingApi.markAsDamaged(selectedPO.poId, {
        locationId: warehouse.locationId,
        expiryDate,
        productionDate: productionDate || undefined,
        batchNumber: batchNumber || undefined
      });
      setPurchaseOrders((prev) => prev.filter((item) => item.poId !== selectedPO?.poId));
      toast.success('تم إعدام الشحنة وإضافتها للمخزون التالف');
      setDamageModalOpen(false);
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
            <ClipboardCheck className="h-7 w-7 text-emerald-600" />
            استلام أوامر الشراء الخارجية
          </h1>
          <p className="text-gray-500 mt-1">استلام البضائع القادمة من الموردين بعد اعتمادها المالي</p>
        </div>
        <button
          onClick={fetchData}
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
            <button onClick={fetchData} className="mt-4 px-4 py-2 bg-emerald-600 text-white rounded-lg hover:bg-emerald-700 transition-colors">
              إعادة المحاولة
            </button>
          </div>
        ) : purchaseOrders.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Package className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد أوامر شراء خارجية قيد الانتظار</p>
            <p className="text-sm mt-1">لا توجد بضائع موردين جاهزة للاستلام حالياً</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-right">
              <thead className="bg-gray-50 border-b border-gray-200">
                <tr>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">رقم أمر الشراء</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">المورد</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">تاريخ الطلب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">عدد الأصناف</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600">الإجمالي</th>
                  <th className="px-6 py-4 text-sm font-semibold text-gray-600 text-center">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {purchaseOrders.map((po) => {
                  const isLoading = actionLoading === po.poId;
                  return (
                    <tr key={po.poId} className="hover:bg-gray-50 transition-colors">
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">{po.poNumber || `PO-${po.poId}`}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">{po.supplierName}</td>
                      <td className="px-6 py-4 text-sm text-gray-700">{formatDate(po.orderDate)}</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">{po.itemsCount || po.items?.length || 0} صنف</td>
                      <td className="px-6 py-4 text-sm font-bold text-gray-900">EGP {po.grandTotal?.toLocaleString() || po.totalAmount?.toLocaleString() || '0'}</td>
                      <td className="px-6 py-4">
                        {po.status === 'READY_FOR_RECEIVING' && <span className="px-3 py-1 bg-green-100 text-green-800 rounded-full text-xs font-medium">جاهز للاستلام</span>}
                        {po.status === 'AWAITING_REPLACEMENT' && <span className="px-3 py-1 bg-blue-100 text-blue-800 rounded-full text-xs font-medium">بانتظار بديل</span>}
                        {po.status === 'VENDOR_REJECTED_RETURN' && <span className="px-3 py-1 bg-red-100 text-red-800 rounded-full text-xs font-medium">المورد رفض المرتجع</span>}
                      </td>
                      <td className="px-6 py-4 text-center">
                        {po.status === 'VENDOR_REJECTED_RETURN' ? (
                          <div className="flex items-center justify-center gap-2">
                            <button
                              onClick={() => openDamageModal(po)}
                              disabled={isLoading}
                              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                                isLoading
                                  ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                  : 'bg-red-600 hover:bg-red-700 text-white shadow-sm'
                              }`}
                            >
                              <AlertCircle className="w-4 h-4" />
                              إعدام كـ تالف
                            </button>
                          </div>
                        ) : (
                          <div className="flex items-center justify-center gap-2">
                            <button
                              onClick={() => openAcceptModal(po)}
                              disabled={isLoading}
                              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                                isLoading
                                  ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                                  : 'bg-emerald-600 hover:bg-emerald-700 text-white shadow-sm'
                              }`}
                            >
                              {isLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <CheckCircle className="w-4 h-4" />}
                              إضافة للمخزون
                            </button>
                            <button
                              onClick={() => handleDecline(po)}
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

      {/* Acceptance Modal */}
      {acceptModalOpen && selectedPO && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" dir="rtl">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full overflow-hidden" onClick={(e) => e.stopPropagation()}>
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h2 className="text-xl font-semibold text-gray-900">استلام بضاعة المورد ({selectedPO.poNumber || selectedPO.poId})</h2>
              <button onClick={() => setAcceptModalOpen(false)} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
                <X className="w-5 h-5 text-gray-500" />
              </button>
            </div>
            
            <div className="p-6 space-y-4">
              <p className="text-sm text-gray-600">
                الرجاء استكمال بيانات التشغيلة وتحديد المخزن الذي سيتم إيداع بضاعة المورد فيه:
              </p>
              
              <div className="space-y-3">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ الصلاحية <span className="text-red-500">*</span></label>
                  <input
                    type="date"
                    value={expiryDate}
                    onChange={(e) => setExpiryDate(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ الإنتاج</label>
                  <input
                    type="date"
                    value={productionDate}
                    onChange={(e) => setProductionDate(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">رقم التشغيلة</label>
                  <input
                    type="text"
                    value={batchNumber}
                    onChange={(e) => setBatchNumber(e.target.value)}
                    placeholder="يتم توليده تلقائياً إذا ترك فارغاً"
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">المخزن المستلم <span className="text-red-500">*</span></label>
                  <select
                    value={selectedWarehouseId}
                    onChange={(e) => setSelectedWarehouseId(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="">-- اختر المخزن --</option>
                    {warehouses.filter(w => w.locationId).map(w => (
                      <option key={w.id} value={w.id}>{w.name}</option>
                    ))}
                  </select>
                  {!warehouses.some(w => w.locationId) && (
                    <p className="text-xs text-red-500 mt-2">تحذير: لا توجد مخازن مرتبطة بمواقع في النظام. يجب إنشاء مخزن بموقع أولاً.</p>
                  )}
                </div>
              </div>
            </div>

            <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3 bg-gray-50">
              <button
                onClick={() => setAcceptModalOpen(false)}
                disabled={actionLoading !== null}
                className="px-4 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-100 transition-colors font-medium"
              >
                إلغاء
              </button>
              <button
                onClick={handleConfirmAccept}
                disabled={actionLoading !== null || !selectedWarehouseId}
                className="px-4 py-2 bg-emerald-600 text-white rounded-lg hover:bg-emerald-700 transition-colors font-medium flex items-center gap-2 disabled:opacity-50"
              >
                {actionLoading === selectedPO.poId && <Loader2 className="w-4 h-4 animate-spin" />}
                تأكيد الاستلام
              </button>
            </div>
          </div>
        </div>
      )}
      {/* Damage Modal */}
      {damageModalOpen && selectedPO && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" dir="rtl">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full overflow-hidden" onClick={(e) => e.stopPropagation()}>
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h2 className="text-xl font-semibold text-gray-900 flex items-center gap-2">
                <AlertCircle className="w-6 h-6 text-red-500" />
                إعدام بضاعة المورد ({selectedPO.poNumber || selectedPO.poId})
              </h2>
              <button onClick={() => setDamageModalOpen(false)} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
                <X className="w-5 h-5 text-gray-500" />
              </button>
            </div>
            
            <div className="p-6 space-y-4">
              <p className="text-sm text-gray-600">
                المورد يرفض المرتجع. سيتم تحويل هذه البضاعة إلى المخزون التالف (Damaged).
                الرجاء استكمال بيانات التشغيلة وتحديد المخزن الذي سيتم إيداع بضاعة المورد التالفة فيه:
              </p>
              
              <div className="space-y-3">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ الصلاحية <span className="text-red-500">*</span></label>
                  <input
                    type="date"
                    value={expiryDate}
                    onChange={(e) => setExpiryDate(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-red-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ الإنتاج</label>
                  <input
                    type="date"
                    value={productionDate}
                    onChange={(e) => setProductionDate(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-red-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">رقم التشغيلة</label>
                  <input
                    type="text"
                    value={batchNumber}
                    onChange={(e) => setBatchNumber(e.target.value)}
                    placeholder="يتم توليده تلقائياً إذا ترك فارغاً"
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-red-500"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">المخزن <span className="text-red-500">*</span></label>
                  <select
                    value={selectedWarehouseId}
                    onChange={(e) => setSelectedWarehouseId(e.target.value)}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-red-500"
                  >
                    <option value="">-- اختر المخزن --</option>
                    {warehouses.filter(w => w.locationId).map(w => (
                      <option key={w.id} value={w.id}>{w.name}</option>
                    ))}
                  </select>
                </div>
              </div>

            </div>
            
            <div className="px-6 py-4 bg-gray-50 border-t border-gray-100 flex items-center justify-end gap-3">
              <button
                onClick={() => setDamageModalOpen(false)}
                className="px-4 py-2 text-gray-600 font-medium hover:bg-gray-100 rounded-lg transition-colors"
              >
                إلغاء
              </button>
              <button
                onClick={handleConfirmDamaged}
                disabled={actionLoading !== null}
                className={`flex items-center gap-2 px-6 py-2 rounded-lg font-medium text-white transition-colors ${
                  actionLoading !== null ? 'bg-red-400 cursor-not-allowed' : 'bg-red-600 hover:bg-red-700'
                }`}
              >
                {actionLoading === selectedPO.poId ? <Loader2 className="w-5 h-5 animate-spin" /> : <AlertCircle className="w-5 h-5" />}
                تأكيد الإعدام
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
