import { useState, useEffect, useCallback } from 'react';
import {
  ClipboardCheck,
  Plus,
  Search,
  Eye,
  CheckCircle,
  ShieldCheck,
  Loader2,
  X,
  AlertCircle,
  Package,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  receiptsApi,
  warehousesApi,
  purchaseOrdersApi,
  type ReceiptResponse,
  type WarehouseResponse,
  type PurchaseOrderDTO,
  type CreateReceiptRequest,
  type InspectReceiptRequest,
} from '../api/warehouseApi';

// ── Status helpers ──────────────────────────────────────

const STATUS_CONFIG: Record<string, { label: string; style: string }> = {
  PENDING:  { label: 'قيد الانتظار', style: 'bg-gray-100 text-gray-700' },
  BLOCKED:  { label: 'محجوز للفحص',  style: 'bg-orange-100 text-orange-700' },
  RELEASED: { label: 'تم الإفراج',   style: 'bg-green-100 text-green-700' },
  REJECTED: { label: 'مرفوض',        style: 'bg-red-100 text-red-700' },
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

// ══════════════════════════════════════════════════════════
//  Main Page
// ══════════════════════════════════════════════════════════

export default function ReceiptsPage() {
  const [receipts, setReceipts] = useState<ReceiptResponse[]>([]);
  const [warehouses, setWarehouses] = useState<WarehouseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState('');
  const [warehouseFilter, setWarehouseFilter] = useState('');
  const [searchText, setSearchText] = useState('');

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showInspectModal, setShowInspectModal] = useState<ReceiptResponse | null>(null);
  const [showDetailModal, setShowDetailModal] = useState<ReceiptResponse | null>(null);

  const [actionLoading, setActionLoading] = useState<number | null>(null);

  // ── Fetch ─────────────────────────────────────────────

  const fetchReceipts = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const filters: Record<string, any> = {};
      if (statusFilter) filters.status = statusFilter;
      if (warehouseFilter) filters.warehouseId = Number(warehouseFilter);
      const data = await receiptsApi.getReceipts(filters);
      setReceipts(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
      setReceipts([]);
    } finally {
      setLoading(false);
    }
  }, [statusFilter, warehouseFilter]);

  useEffect(() => { fetchReceipts(); }, [fetchReceipts]);

  useEffect(() => {
    warehousesApi.getAll()
      .then((data) => setWarehouses(Array.isArray(data) ? data : []))
      .catch(() => {});
  }, []);

  // ── Actions ───────────────────────────────────────────

  const handleConfirm = async (receipt: ReceiptResponse) => {
    try {
      setActionLoading(receipt.id);
      await receiptsApi.confirmReceipt(receipt.id);
      toast.success('تم تأكيد الاستلام وحجز الكمية بنجاح');
      fetchReceipts();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setActionLoading(null);
    }
  };

  // ── Search filter (client-side on loaded data) ────────

  const filtered = receipts.filter((r) => {
    if (!searchText) return true;
    const q = searchText.toLowerCase();
    return (
      String(r.id).includes(q) ||
      String(r.poId).includes(q) ||
      r.warehouseName?.toLowerCase().includes(q) ||
      r.supplierName?.toLowerCase().includes(q)
    );
  });

  // ── Render ────────────────────────────────────────────

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">إدارة الاستلامات</h1>
          <p className="text-gray-500 mt-1">إنشاء وتأكيد وفحص البضائع الواردة</p>
        </div>
        <button
          onClick={() => setShowCreateModal(true)}
          className="flex items-center gap-2 bg-amber-600 hover:bg-amber-700 text-white px-4 py-2.5 rounded-lg transition-colors font-medium"
        >
          <Plus className="w-5 h-5" />
          <span>إنشاء استلام جديد</span>
        </button>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4">
        <div className="flex flex-wrap items-center gap-4">
          <div className="relative flex-1 min-w-[200px] max-w-md">
            <Search className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 w-5 h-5" />
            <input
              type="text"
              placeholder="بحث برقم الاستلام أو أمر الشراء..."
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
            <option value="PENDING">قيد الانتظار</option>
            <option value="BLOCKED">محجوز للفحص</option>
            <option value="RELEASED">تم الإفراج</option>
            <option value="REJECTED">مرفوض</option>
          </select>
          <select
            value={warehouseFilter}
            onChange={(e) => setWarehouseFilter(e.target.value)}
            className="border border-gray-300 rounded-lg px-4 py-2 text-gray-700 focus:outline-none focus:ring-2 focus:ring-amber-500"
          >
            <option value="">كل المستودعات</option>
            {warehouses.map((w) => (
              <option key={w.id} value={w.id}>{w.name}</option>
            ))}
          </select>
        </div>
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
            <button onClick={fetchReceipts} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700">
              إعادة المحاولة
            </button>
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <ClipboardCheck className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد استلامات</p>
            <p className="text-sm mt-1">ابدأ بإنشاء استلام جديد</p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم الاستلام</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم أمر الشراء</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">المورد</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">المستودع</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الحالة</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">تاريخ الإنشاء</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filtered.map((r) => (
                <tr key={r.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">GR-{r.id}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{r.poId ? `PO-${r.poId}` : '—'}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{r.supplierName || '—'}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{r.warehouseName}</td>
                  <td className="px-6 py-4"><StatusBadge status={r.status} /></td>
                  <td className="px-6 py-4 text-sm text-gray-500">{formatDate(r.createdAt)}</td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => setShowDetailModal(r)}
                        className="p-1.5 text-gray-500 hover:text-blue-600 hover:bg-blue-50 rounded-lg transition-colors"
                        title="عرض التفاصيل"
                      >
                        <Eye className="w-4 h-4" />
                      </button>

                      {r.status === 'PENDING' && (
                        <button
                          onClick={() => handleConfirm(r)}
                          disabled={actionLoading === r.id}
                          className="flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-blue-50 text-blue-700 hover:bg-blue-100 rounded-lg transition-colors disabled:opacity-50"
                        >
                          {actionLoading === r.id ? (
                            <Loader2 className="w-3.5 h-3.5 animate-spin" />
                          ) : (
                            <CheckCircle className="w-3.5 h-3.5" />
                          )}
                          تأكيد الاستلام
                        </button>
                      )}

                      {r.status === 'BLOCKED' && (
                        <button
                          onClick={() => setShowInspectModal(r)}
                          className="flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-amber-50 text-amber-700 hover:bg-amber-100 rounded-lg transition-colors"
                        >
                          <ShieldCheck className="w-3.5 h-3.5" />
                          فحص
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
        <CreateReceiptModal
          warehouses={warehouses}
          onClose={() => setShowCreateModal(false)}
          onSuccess={() => { setShowCreateModal(false); fetchReceipts(); }}
        />
      )}

      {showInspectModal && (
        <InspectionModal
          receipt={showInspectModal}
          onClose={() => setShowInspectModal(null)}
          onSuccess={() => { setShowInspectModal(null); fetchReceipts(); }}
        />
      )}

      {showDetailModal && (
        <DetailModal
          receipt={showDetailModal}
          onClose={() => setShowDetailModal(null)}
        />
      )}
    </div>
  );
}


// ══════════════════════════════════════════════════════════
//  Create Receipt Modal — PO-driven
// ══════════════════════════════════════════════════════════

function CreateReceiptModal({
  warehouses,
  onClose,
  onSuccess,
}: {
  warehouses: WarehouseResponse[];
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [receivablePOs, setReceivablePOs] = useState<PurchaseOrderDTO[]>([]);
  const [loadingPOs, setLoadingPOs] = useState(true);

  const [selectedPOId, setSelectedPOId] = useState('');
  const [warehouseId, setWarehouseId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const selectedPO = receivablePOs.find((po) => String(po.poId) === selectedPOId);

  useEffect(() => {
    purchaseOrdersApi.getReceivable()
      .then((data) => setReceivablePOs(Array.isArray(data) ? data : []))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoadingPOs(false));
  }, []);

  const validate = (): boolean => {
    const e: Record<string, string> = {};
    if (!selectedPOId) e.poId = 'هذا الحقل مطلوب';
    if (!warehouseId) e.warehouseId = 'هذا الحقل مطلوب';
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async () => {
    if (!validate()) return;
    try {
      setSubmitting(true);
      const request: CreateReceiptRequest = {
        poId: Number(selectedPOId),
        warehouseId: Number(warehouseId),
      };
      await receiptsApi.createReceipt(request);
      toast.success('تم إنشاء الاستلام بنجاح');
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
          <h2 className="text-xl font-semibold">إنشاء استلام جديد</h2>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 overflow-y-auto max-h-[calc(90vh-140px)] space-y-6">
          {/* PO + Warehouse */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                أمر الشراء <span className="text-red-500">*</span>
              </label>
              {loadingPOs ? (
                <div className="flex items-center gap-2 text-gray-400 py-2">
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span className="text-sm">جاري تحميل أوامر الشراء...</span>
                </div>
              ) : receivablePOs.length === 0 ? (
                <p className="text-sm text-gray-500 py-2">لا توجد أوامر شراء متاحة للاستلام</p>
              ) : (
                <select
                  value={selectedPOId}
                  onChange={(e) => setSelectedPOId(e.target.value)}
                  className={`w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors.poId ? 'border-red-400' : 'border-gray-200'}`}
                >
                  <option value="">اختر أمر الشراء</option>
                  {receivablePOs.map((po) => (
                    <option key={po.poId} value={po.poId}>
                      {po.poNumber} — {po.supplierName} ({po.itemsCount} أصناف)
                    </option>
                  ))}
                </select>
              )}
              {errors.poId && <p className="text-red-500 text-xs mt-1">{errors.poId}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                المستودع <span className="text-red-500">*</span>
              </label>
              <select
                value={warehouseId}
                onChange={(e) => setWarehouseId(e.target.value)}
                className={`w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 ${errors.warehouseId ? 'border-red-400' : 'border-gray-200'}`}
              >
                <option value="">اختر المستودع</option>
                {warehouses.map((w) => (
                  <option key={w.id} value={w.id}>{w.name}</option>
                ))}
              </select>
              {errors.warehouseId && <p className="text-red-500 text-xs mt-1">{errors.warehouseId}</p>}
            </div>
          </div>

          {/* PO Details (read-only) */}
          {selectedPO && (
            <div className="space-y-4">
              {/* PO summary */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                {[
                  { label: 'رقم الأمر', value: selectedPO.poNumber },
                  { label: 'المورد', value: selectedPO.supplierName },
                  { label: 'عدد الأصناف', value: String(selectedPO.itemsCount) },
                  { label: 'الإجمالي', value: selectedPO.grandTotal ? `${selectedPO.grandTotal} ${selectedPO.currency || ''}` : '—' },
                ].map((item) => (
                  <div key={item.label} className="bg-amber-50 border border-amber-200 rounded-lg p-3">
                    <p className="text-xs text-amber-600 mb-0.5">{item.label}</p>
                    <p className="text-sm font-semibold text-amber-900">{item.value}</p>
                  </div>
                ))}
              </div>

              {/* Items table */}
              <div>
                <h3 className="text-sm font-semibold text-gray-700 mb-2 flex items-center gap-2">
                  <Package className="w-4 h-4" />
                  أصناف أمر الشراء
                </h3>
                <div className="border border-gray-200 rounded-lg overflow-hidden">
                  <table className="w-full text-sm">
                    <thead className="bg-gray-50">
                      <tr>
                        <th className="text-right px-4 py-2 text-xs text-gray-500">المنتج</th>
                        <th className="text-right px-4 py-2 text-xs text-gray-500">SKU</th>
                        <th className="text-right px-4 py-2 text-xs text-gray-500">الكمية المطلوبة</th>
                        <th className="text-right px-4 py-2 text-xs text-gray-500">سعر الوحدة</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-100">
                      {selectedPO.items.map((item) => (
                        <tr key={item.lineId}>
                          <td className="px-4 py-2.5 font-medium text-gray-900">{item.productName}</td>
                          <td className="px-4 py-2.5 text-gray-500 font-mono text-xs">{item.productSku || '—'}</td>
                          <td className="px-4 py-2.5 text-gray-900 font-semibold">{item.quantity}</td>
                          <td className="px-4 py-2.5 text-gray-600">{item.unitPrice}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <p className="text-xs text-gray-400 mt-2">
                  سيتم إنشاء سطور الاستلام تلقائياً من أصناف أمر الشراء
                </p>
              </div>
            </div>
          )}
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
            disabled={submitting || !selectedPOId || loadingPOs}
            className="px-6 py-2.5 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            حفظ
          </button>
        </div>
      </div>
    </div>
  );
}


// ══════════════════════════════════════════════════════════
//  Inspection Modal
// ══════════════════════════════════════════════════════════

function InspectionModal({
  receipt,
  onClose,
  onSuccess,
}: {
  receipt: ReceiptResponse;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [decision, setDecision] = useState<'PASSED' | 'FAILED' | ''>('');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async () => {
    if (!decision) {
      setError('يجب اختيار القرار');
      return;
    }
    try {
      setSubmitting(true);
      setError('');
      const request: InspectReceiptRequest = {
        decision,
        notes: notes || undefined,
      };
      await receiptsApi.inspectReceipt(receipt.id, request);
      if (decision === 'PASSED') {
        toast.success('تم الإفراج عن الكمية بنجاح');
      } else {
        toast.success('تم رفض الاستلام');
      }
      onSuccess();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div className="bg-white rounded-2xl shadow-xl max-w-lg w-full" onClick={(e) => e.stopPropagation()}>
        {/* Header */}
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
          <h2 className="text-xl font-semibold">فحص الاستلام GR-{receipt.id}</h2>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 space-y-6">
          <div className="bg-gray-50 rounded-lg p-4 text-sm space-y-1">
            <p><span className="text-gray-500">المستودع:</span> {receipt.warehouseName}</p>
            <p><span className="text-gray-500">المورد:</span> {receipt.supplierName || '—'}</p>
            <p><span className="text-gray-500">أمر الشراء:</span> {receipt.poId ? `PO-${receipt.poId}` : '—'}</p>
            <p><span className="text-gray-500">عدد الأصناف:</span> {receipt.lines?.length || 0}</p>
          </div>

          {/* Decision */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-3">القرار <span className="text-red-500">*</span></label>
            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => { setDecision('PASSED'); setError(''); }}
                className={`p-4 rounded-xl border-2 transition-all text-center ${
                  decision === 'PASSED'
                    ? 'border-green-500 bg-green-50 text-green-700'
                    : 'border-gray-200 hover:border-green-300 text-gray-600'
                }`}
              >
                <CheckCircle className={`w-8 h-8 mx-auto mb-2 ${decision === 'PASSED' ? 'text-green-500' : 'text-gray-400'}`} />
                <span className="font-medium">قبول</span>
                <p className="text-xs mt-1 text-gray-500">إفراج عن الكمية</p>
              </button>
              <button
                type="button"
                onClick={() => { setDecision('FAILED'); setError(''); }}
                className={`p-4 rounded-xl border-2 transition-all text-center ${
                  decision === 'FAILED'
                    ? 'border-red-500 bg-red-50 text-red-700'
                    : 'border-gray-200 hover:border-red-300 text-gray-600'
                }`}
              >
                <AlertCircle className={`w-8 h-8 mx-auto mb-2 ${decision === 'FAILED' ? 'text-red-500' : 'text-gray-400'}`} />
                <span className="font-medium">رفض</span>
                <p className="text-xs mt-1 text-gray-500">إرجاع البضائع</p>
              </button>
            </div>
            {error && <p className="text-red-500 text-xs mt-2">{error}</p>}
          </div>

          {/* Notes */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">ملاحظات</label>
            <textarea
              rows={3}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="أضف ملاحظات حول الفحص..."
              className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
            />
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
            disabled={submitting || !decision}
            className={`px-6 py-2.5 text-white rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2 ${
              decision === 'FAILED' ? 'bg-red-600 hover:bg-red-700' : 'bg-green-600 hover:bg-green-700'
            }`}
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            {decision === 'FAILED' ? 'تأكيد الرفض' : 'تأكيد القبول'}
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
  receipt,
  onClose,
}: {
  receipt: ReceiptResponse;
  onClose: () => void;
}) {
  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div className="bg-white rounded-2xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-hidden" onClick={(e) => e.stopPropagation()}>
        {/* Header */}
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <h2 className="text-xl font-semibold">تفاصيل الاستلام GR-{receipt.id}</h2>
            <StatusBadge status={receipt.status} />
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
              { label: 'أمر الشراء', value: receipt.poId ? `PO-${receipt.poId}` : '—' },
              { label: 'المستودع', value: receipt.warehouseName },
              { label: 'المورد', value: receipt.supplierName || '—' },
              { label: 'تاريخ الإنشاء', value: formatDate(receipt.createdAt) },
            ].map((item) => (
              <div key={item.label} className="bg-gray-50 rounded-lg p-3">
                <p className="text-xs text-gray-500 mb-1">{item.label}</p>
                <p className="text-sm font-medium text-gray-900">{item.value}</p>
              </div>
            ))}
          </div>

          {/* Line Items */}
          <div>
            <h3 className="text-sm font-semibold text-gray-700 mb-3">الأصناف المستلمة ({receipt.lines?.length || 0})</h3>
            {receipt.lines && receipt.lines.length > 0 ? (
              <div className="border border-gray-200 rounded-lg overflow-hidden">
                <table className="w-full text-sm">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">المنتج</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">الكمية المطلوبة</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">الكمية المستلمة</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">رقم الدفعة</th>
                      <th className="text-right px-4 py-2 text-xs text-gray-500">تاريخ الصلاحية</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {receipt.lines.map((line) => (
                      <tr key={line.id}>
                        <td className="px-4 py-2.5 font-medium text-gray-900">{line.productName}</td>
                        <td className="px-4 py-2.5 text-gray-600">{line.orderedQuantity ?? '—'}</td>
                        <td className="px-4 py-2.5 text-gray-900 font-semibold">{line.qtyReceived}</td>
                        <td className="px-4 py-2.5 text-gray-600 font-mono text-xs">{line.batchNumber || '—'}</td>
                        <td className="px-4 py-2.5 text-gray-600">{line.expiryDate || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <p className="text-gray-400 text-sm">لا توجد أصناف</p>
            )}
          </div>

          {/* Inspections */}
          {receipt.inspections && receipt.inspections.length > 0 && (
            <div>
              <h3 className="text-sm font-semibold text-gray-700 mb-3">سجل الفحص</h3>
              <div className="space-y-2">
                {receipt.inspections.map((insp) => (
                  <div key={insp.id} className={`border rounded-lg p-3 ${
                    insp.status === 'PASSED' ? 'border-green-200 bg-green-50' : 'border-red-200 bg-red-50'
                  }`}>
                    <div className="flex items-center justify-between mb-1">
                      <span className={`text-sm font-medium ${insp.status === 'PASSED' ? 'text-green-700' : 'text-red-700'}`}>
                        {insp.status === 'PASSED' ? 'قبول — تم الإفراج' : 'رفض — تم الإرجاع'}
                      </span>
                      <span className="text-xs text-gray-500">{formatDate(insp.inspectedAt)}</span>
                    </div>
                    {insp.notes && <p className="text-sm text-gray-600">{insp.notes}</p>}
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
