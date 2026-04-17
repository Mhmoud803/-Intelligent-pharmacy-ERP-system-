import { useState, useEffect, useCallback } from 'react';
import {
  ArrowRightLeft,
  Plus,
  Search,
  Eye,
  Truck,
  PackageCheck,
  Loader2,
  X,
  AlertCircle,
  Trash2,
  Package,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  transfersApi,
  warehousesApi,
  productsApi,
  type TransferResponse,
  type WarehouseResponse,
  type ProductDTO,
  type CreateTransferRequest,
} from '../api/warehouseApi';

// ── Status helpers ──────────────────────────────────────

const STATUS_CONFIG: Record<string, { label: string; style: string }> = {
  PENDING:    { label: 'معلق',      style: 'bg-yellow-100 text-yellow-800' },
  IN_TRANSIT: { label: 'في الطريق', style: 'bg-blue-100 text-blue-800' },
  COMPLETED:  { label: 'مكتمل',     style: 'bg-green-100 text-green-800' },
  CANCELLED:  { label: 'ملغى',      style: 'bg-gray-100 text-gray-800' },
};

function StatusBadge({ status }: { status: string }) {
  const cfg = STATUS_CONFIG[status] || { label: status, style: 'bg-gray-100 text-gray-600' };
  return (
    <span className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium ${cfg.style}`}>
      {cfg.label}
    </span>
  );
}

function formatDate(iso: string | null): string {
  if (!iso) return '—';
  try {
    return new Intl.DateTimeFormat('ar-EG', {
      year: 'numeric', month: 'short', day: 'numeric',
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

// ══════════════════════════════════════════════════════════
//  Main Page
// ══════════════════════════════════════════════════════════

export default function TransfersPage() {
  const [transfers, setTransfers] = useState<TransferResponse[]>([]);
  const [warehouses, setWarehouses] = useState<WarehouseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState('');
  const [searchText, setSearchText] = useState('');

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showDetailModal, setShowDetailModal] = useState<TransferResponse | null>(null);
  const [actionLoading, setActionLoading] = useState<number | null>(null);

  // ── Fetch ─────────────────────────────────────────────

  const fetchTransfers = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const filters: Record<string, any> = {};
      if (statusFilter) filters.status = statusFilter;
      const data = await transfersApi.getTransfers(filters);
      setTransfers(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
      setTransfers([]);
    } finally {
      setLoading(false);
    }
  }, [statusFilter]);

  useEffect(() => { fetchTransfers(); }, [fetchTransfers]);

  useEffect(() => {
    warehousesApi.getAll()
      .then((data) => setWarehouses(Array.isArray(data) ? data : []))
      .catch(() => {});
  }, []);

  // ── Actions ───────────────────────────────────────────

  const handleDispatch = async (transfer: TransferResponse) => {
    try {
      setActionLoading(transfer.id);
      await transfersApi.dispatchTransfer(transfer.id);
      toast.success('تم إرسال التحويل بنجاح');
      fetchTransfers();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  const handleReceive = async (transfer: TransferResponse) => {
    try {
      setActionLoading(transfer.id);
      await transfersApi.receiveTransfer(transfer.id);
      toast.success('تم استلام التحويل بنجاح');
      fetchTransfers();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  // ── Client-side search ────────────────────────────────

  const filtered = transfers.filter((t) => {
    if (!searchText) return true;
    const q = searchText.toLowerCase();
    return (
      String(t.id).includes(q) ||
      t.sourceWarehouseName?.toLowerCase().includes(q) ||
      t.destinationWarehouseName?.toLowerCase().includes(q)
    );
  });

  // ── Render ────────────────────────────────────────────

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">إدارة التحويلات</h1>
          <p className="text-gray-500 mt-1">تحويل المنتجات بين المستودعات</p>
        </div>
        <button
          onClick={() => setShowCreateModal(true)}
          className="flex items-center gap-2 bg-amber-600 hover:bg-amber-700 text-white px-4 py-2.5 rounded-lg transition-colors font-medium"
        >
          <Plus className="w-5 h-5" />
          <span>تحويل جديد</span>
        </button>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4">
        <div className="flex flex-wrap items-center gap-4">
          <div className="relative flex-1 min-w-[200px] max-w-md">
            <Search className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 w-5 h-5" />
            <input
              type="text"
              placeholder="بحث برقم التحويل أو اسم المستودع..."
              value={searchText}
              onChange={(e) => setSearchText(e.target.value)}
              className="w-full pr-10 pl-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
            />
          </div>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="border border-gray-300 rounded-lg px-4 py-2 text-gray-700 focus:outline-none focus:ring-2 focus:ring-amber-500"
          >
            <option value="">كل الحالات</option>
            <option value="PENDING">معلق</option>
            <option value="IN_TRANSIT">في الطريق</option>
            <option value="COMPLETED">مكتمل</option>
            <option value="CANCELLED">ملغى</option>
          </select>
        </div>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { label: 'الإجمالي', value: transfers.length, color: 'bg-gray-50 text-gray-700' },
          { label: 'معلق', value: transfers.filter(t => t.status === 'PENDING').length, color: 'bg-yellow-50 text-yellow-700' },
          { label: 'في الطريق', value: transfers.filter(t => t.status === 'IN_TRANSIT').length, color: 'bg-blue-50 text-blue-700' },
          { label: 'مكتمل', value: transfers.filter(t => t.status === 'COMPLETED').length, color: 'bg-green-50 text-green-700' },
        ].map((card) => (
          <div key={card.label} className={`${card.color} rounded-xl p-4 border`}>
            <p className="text-sm font-medium">{card.label}</p>
            <p className="text-2xl font-bold mt-1">{card.value}</p>
          </div>
        ))}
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
            <button onClick={fetchTransfers} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700">
              إعادة المحاولة
            </button>
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <ArrowRightLeft className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد تحويلات</p>
            <p className="text-sm mt-1">ابدأ بإنشاء تحويل جديد</p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم التحويل</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">من</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">إلى</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الكمية</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الحالة</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">التاريخ</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filtered.map((t) => (
                <tr key={t.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">TR-{t.id}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{t.sourceWarehouseName}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{t.destinationWarehouseName}</td>
                  <td className="px-6 py-4 text-sm text-gray-900 font-semibold">{t.totalQuantity}</td>
                  <td className="px-6 py-4"><StatusBadge status={t.status} /></td>
                  <td className="px-6 py-4 text-sm text-gray-500">{formatDate(t.transferDate)}</td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => setShowDetailModal(t)}
                        className="p-1.5 text-gray-500 hover:text-blue-600 hover:bg-blue-50 rounded-lg transition-colors"
                        title="عرض التفاصيل"
                      >
                        <Eye className="w-4 h-4" />
                      </button>

                      {t.status === 'PENDING' && (
                        <button
                          onClick={() => handleDispatch(t)}
                          disabled={actionLoading === t.id}
                          className="flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-blue-50 text-blue-700 hover:bg-blue-100 rounded-lg transition-colors disabled:opacity-50"
                        >
                          {actionLoading === t.id ? (
                            <Loader2 className="w-3.5 h-3.5 animate-spin" />
                          ) : (
                            <Truck className="w-3.5 h-3.5" />
                          )}
                          إرسال
                        </button>
                      )}

                      {t.status === 'IN_TRANSIT' && (
                        <button
                          onClick={() => handleReceive(t)}
                          disabled={actionLoading === t.id}
                          className="flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-green-50 text-green-700 hover:bg-green-100 rounded-lg transition-colors disabled:opacity-50"
                        >
                          {actionLoading === t.id ? (
                            <Loader2 className="w-3.5 h-3.5 animate-spin" />
                          ) : (
                            <PackageCheck className="w-3.5 h-3.5" />
                          )}
                          استلام
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* ── Modals ─────────────────────────────────────── */}
      {showCreateModal && (
        <CreateTransferModal
          warehouses={warehouses}
          onClose={() => setShowCreateModal(false)}
          onSuccess={() => { setShowCreateModal(false); fetchTransfers(); }}
        />
      )}

      {showDetailModal && (
        <DetailModal
          transfer={showDetailModal}
          onClose={() => setShowDetailModal(null)}
        />
      )}
    </div>
  );
}


// ══════════════════════════════════════════════════════════
//  Create Transfer Modal
// ══════════════════════════════════════════════════════════

interface ItemRow {
  key: number;
  productId: string;
  batchNumber: string;
  quantity: string;
}

let nextKey = 1;

function CreateTransferModal({
  warehouses,
  onClose,
  onSuccess,
}: {
  warehouses: WarehouseResponse[];
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [sourceWarehouseId, setSourceWarehouseId] = useState('');
  const [destinationWarehouseId, setDestinationWarehouseId] = useState('');
  const [items, setItems] = useState<ItemRow[]>([{ key: nextKey++, productId: '', batchNumber: '', quantity: '' }]);
  const [submitting, setSubmitting] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const [products, setProducts] = useState<ProductDTO[]>([]);
  const [loadingProducts, setLoadingProducts] = useState(true);

  useEffect(() => {
    productsApi.search()
      .then((data) => setProducts(data.content || []))
      .catch(() => {})
      .finally(() => setLoadingProducts(false));
  }, []);

  const addItem = () => {
    setItems([...items, { key: nextKey++, productId: '', batchNumber: '', quantity: '' }]);
  };

  const removeItem = (key: number) => {
    if (items.length <= 1) return;
    setItems(items.filter((i) => i.key !== key));
  };

  const updateItem = (key: number, field: keyof ItemRow, value: string) => {
    setItems(items.map((i) => (i.key === key ? { ...i, [field]: value } : i)));
  };

  const validate = (): boolean => {
    const e: Record<string, string> = {};
    if (!sourceWarehouseId) e.source = 'هذا الحقل مطلوب';
    if (!destinationWarehouseId) e.destination = 'هذا الحقل مطلوب';
    if (sourceWarehouseId && destinationWarehouseId && sourceWarehouseId === destinationWarehouseId) {
      e.destination = 'يجب أن يختلف المستودع الوجهة عن المصدر';
    }
    items.forEach((item, idx) => {
      if (!item.productId) e[`product_${idx}`] = 'اختر منتج';
      if (!item.quantity || Number(item.quantity) <= 0) e[`qty_${idx}`] = 'الكمية يجب أن تكون أكبر من صفر';
    });
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async () => {
    if (!validate()) return;
    try {
      setSubmitting(true);
      const request: CreateTransferRequest = {
        sourceWarehouseId: Number(sourceWarehouseId),
        destinationWarehouseId: Number(destinationWarehouseId),
        items: items.map((i) => ({
          productId: Number(i.productId),
          batchNumber: i.batchNumber || undefined,
          quantity: Number(i.quantity),
        })),
      };
      await transfersApi.createTransfer(request);
      toast.success('تم إنشاء التحويل بنجاح');
      onSuccess();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div className="bg-white rounded-2xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-hidden" onClick={(e) => e.stopPropagation()}>
        {/* Header */}
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
          <h2 className="text-xl font-semibold">إنشاء تحويل جديد</h2>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 overflow-y-auto max-h-[calc(90vh-140px)] space-y-6">
          {/* Warehouses */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                المستودع المصدر <span className="text-red-500">*</span>
              </label>
              <select
                value={sourceWarehouseId}
                onChange={(e) => setSourceWarehouseId(e.target.value)}
                className={`w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors.source ? 'border-red-400' : 'border-gray-200'}`}
              >
                <option value="">اختر المستودع المصدر</option>
                {warehouses.map((w) => (
                  <option key={w.id} value={w.id}>{w.name}</option>
                ))}
              </select>
              {errors.source && <p className="text-red-500 text-xs mt-1">{errors.source}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                المستودع الوجهة <span className="text-red-500">*</span>
              </label>
              <select
                value={destinationWarehouseId}
                onChange={(e) => setDestinationWarehouseId(e.target.value)}
                className={`w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors.destination ? 'border-red-400' : 'border-gray-200'}`}
              >
                <option value="">اختر المستودع الوجهة</option>
                {warehouses.filter(w => String(w.id) !== sourceWarehouseId).map((w) => (
                  <option key={w.id} value={w.id}>{w.name}</option>
                ))}
              </select>
              {errors.destination && <p className="text-red-500 text-xs mt-1">{errors.destination}</p>}
            </div>
          </div>

          {/* Items */}
          <div>
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-gray-700 flex items-center gap-2">
                <Package className="w-4 h-4" />
                المنتجات المراد تحويلها
              </h3>
              <button
                type="button"
                onClick={addItem}
                className="flex items-center gap-1 text-sm text-amber-600 hover:text-amber-700 font-medium"
              >
                <Plus className="w-4 h-4" />
                إضافة منتج
              </button>
            </div>

            {loadingProducts ? (
              <div className="flex items-center gap-2 text-gray-400 py-4">
                <Loader2 className="w-4 h-4 animate-spin" />
                <span className="text-sm">جاري تحميل المنتجات...</span>
              </div>
            ) : (
              <div className="space-y-3">
                {items.map((item, idx) => (
                  <div key={item.key} className="grid grid-cols-12 gap-3 items-start border border-gray-100 rounded-lg p-3 bg-gray-50">
                    <div className="col-span-5">
                      <label className="block text-xs text-gray-500 mb-1">المنتج <span className="text-red-500">*</span></label>
                      <select
                        value={item.productId}
                        onChange={(e) => updateItem(item.key, 'productId', e.target.value)}
                        className={`w-full px-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors[`product_${idx}`] ? 'border-red-400' : 'border-gray-200'}`}
                      >
                        <option value="">اختر المنتج</option>
                        {products.map((p) => (
                          <option key={p.id} value={p.id}>{p.name}</option>
                        ))}
                      </select>
                      {errors[`product_${idx}`] && <p className="text-red-500 text-xs mt-1">{errors[`product_${idx}`]}</p>}
                    </div>
                    <div className="col-span-3">
                      <label className="block text-xs text-gray-500 mb-1">رقم الدفعة</label>
                      <input
                        type="text"
                        value={item.batchNumber}
                        onChange={(e) => updateItem(item.key, 'batchNumber', e.target.value)}
                        placeholder="اختياري"
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-amber-500"
                      />
                    </div>
                    <div className="col-span-3">
                      <label className="block text-xs text-gray-500 mb-1">الكمية <span className="text-red-500">*</span></label>
                      <input
                        type="number"
                        min="1"
                        value={item.quantity}
                        onChange={(e) => updateItem(item.key, 'quantity', e.target.value)}
                        placeholder="0"
                        className={`w-full px-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors[`qty_${idx}`] ? 'border-red-400' : 'border-gray-200'}`}
                      />
                      {errors[`qty_${idx}`] && <p className="text-red-500 text-xs mt-1">{errors[`qty_${idx}`]}</p>}
                    </div>
                    <div className="col-span-1 flex items-end pb-1">
                      <button
                        type="button"
                        onClick={() => removeItem(item.key)}
                        disabled={items.length <= 1}
                        className="p-2 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-lg transition-colors disabled:opacity-30 disabled:cursor-not-allowed"
                        title="حذف"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3">
          <button
            onClick={onClose}
            disabled={submitting}
            className="px-6 py-2.5 border border-gray-200 rounded-lg text-gray-700 hover:bg-gray-50 transition-colors"
          >
            إلغاء
          </button>
          <button
            onClick={handleSubmit}
            disabled={submitting || loadingProducts}
            className="px-6 py-2.5 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            إنشاء التحويل
          </button>
        </div>
      </div>
    </div>
  );
}


// ══════════════════════════════════════════════════════════
//  Detail Modal
// ══════════════════════════════════════════════════════════

function DetailModal({
  transfer,
  onClose,
}: {
  transfer: TransferResponse;
  onClose: () => void;
}) {
  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div className="bg-white rounded-2xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-hidden" onClick={(e) => e.stopPropagation()}>
        {/* Header */}
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <h2 className="text-xl font-semibold">تفاصيل التحويل TR-{transfer.id}</h2>
            <StatusBadge status={transfer.status} />
          </div>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 overflow-y-auto max-h-[calc(90vh-80px)] space-y-6">
          {/* Summary */}
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {[
              { label: 'من مستودع', value: transfer.sourceWarehouseName },
              { label: 'إلى مستودع', value: transfer.destinationWarehouseName },
              { label: 'إجمالي الكمية', value: String(transfer.totalQuantity) },
              { label: 'التاريخ', value: formatDate(transfer.transferDate) },
            ].map((item) => (
              <div key={item.label} className="bg-gray-50 rounded-lg p-3">
                <p className="text-xs text-gray-500 mb-1">{item.label}</p>
                <p className="text-sm font-medium text-gray-900">{item.value}</p>
              </div>
            ))}
          </div>

          {/* Items */}
          <div>
            <h3 className="text-sm font-semibold text-gray-700 mb-3">
              المنتجات المحولة ({transfer.items?.length || 0})
            </h3>
            {transfer.items && transfer.items.length > 0 ? (
              <div className="border border-gray-200 rounded-lg overflow-hidden">
                <table className="w-full text-sm">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">المنتج</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">رقم الدفعة</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">الكمية</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {transfer.items.map((item) => (
                      <tr key={item.id}>
                        <td className="px-4 py-2.5 font-medium text-gray-900">{item.productName}</td>
                        <td className="px-4 py-2.5 text-gray-600 font-mono text-xs">{item.batchNumber || '—'}</td>
                        <td className="px-4 py-2.5 text-gray-900 font-semibold">{item.quantity}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <p className="text-gray-400 text-sm">لا توجد عناصر</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
