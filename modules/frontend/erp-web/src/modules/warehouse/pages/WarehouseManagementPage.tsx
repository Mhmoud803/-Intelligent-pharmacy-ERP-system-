import { useState, useEffect, useCallback } from 'react';
import {
  Warehouse,
  Plus,
  Loader2,
  AlertCircle,
  X,
  CheckCircle2,
  Building,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  warehouseManagementApi,
  WarehouseResponse,
  CreateSubWarehousePayload,
  SubWarehouseResponse,
} from '../api/warehouseApi';
import { useAuth } from '../../auth/AuthContext';

const MAIN_WAREHOUSE_ID = '11111111-1111-1111-1111-111111111111';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export default function WarehouseManagementPage() {
  const { locationId, hasAnyRole } = useAuth();
  const [warehouses, setWarehouses] = useState<WarehouseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);

  // Access guard: only main warehouse admin OR super admin
  const isMainWarehouse = locationId === MAIN_WAREHOUSE_ID;
  const isSuperAdmin = hasAnyRole(['ADMIN', 'GENERAL_MANAGER', 'ROLE_ADMIN']);
  const canManage = isMainWarehouse || isSuperAdmin;

  const fetchWarehouses = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await warehouseManagementApi.getAll();
      setWarehouses(data);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchWarehouses();
  }, [fetchWarehouses]);

  if (!canManage) {
    return (
      <div className="flex flex-col items-center justify-center h-64 text-gray-400" dir="rtl">
        <AlertCircle className="w-12 h-12 mb-3 text-red-400" />
        <p className="text-lg font-medium text-red-500">غير مصرح</p>
        <p className="text-sm mt-1">هذه الصفحة متاحة فقط لمدير المستودع الرئيسي أو المدير العام</p>
      </div>
    );
  }

  return (
    <div className="space-y-6" dir="rtl">
      {/* ── Header ─────────────────────────────────────── */}
      <div className="bg-gradient-to-l from-amber-50 to-white rounded-2xl border border-amber-100 p-6 flex items-center justify-between shadow-sm">
        <div className="flex items-center gap-4">
          <div className="p-3 bg-amber-100 rounded-xl">
            <Warehouse className="w-7 h-7 text-amber-600" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">إدارة المستودعات</h1>
            <p className="text-gray-500 text-sm mt-0.5">إنشاء وإدارة المستودعات الفرعية — يُميَّز كل مستودع بمعرّف UUID فريد</p>
          </div>
        </div>
        <button
          onClick={() => setShowCreateModal(true)}
          className="flex items-center gap-2 bg-amber-600 hover:bg-amber-700 active:scale-95 text-white px-5 py-2.5 rounded-xl transition-all duration-150 font-semibold shadow-md shadow-amber-200"
        >
          <Plus className="w-5 h-5" />
          مستودع فرعي جديد
        </button>
      </div>

      {/* ── Table ──────────────────────────────────────── */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-20 text-gray-400">
            <Loader2 className="w-10 h-10 animate-spin mb-3 text-amber-500" />
            <p className="text-base">جاري تحميل المستودعات...</p>
          </div>
        ) : error ? (
          <div className="flex flex-col items-center justify-center py-20 text-red-500">
            <AlertCircle className="w-10 h-10 mb-3" />
            <p className="text-base font-medium">حدث خطأ</p>
            <p className="text-sm mt-1 text-gray-500">{error}</p>
            <button onClick={fetchWarehouses} className="mt-4 px-5 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors text-sm">
              إعادة المحاولة
            </button>
          </div>
        ) : warehouses.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-20 text-gray-400">
            <Building className="w-14 h-14 mb-3" />
            <p className="text-lg font-medium">لا توجد مستودعات</p>
            <p className="text-sm mt-1">ابدأ بإنشاء مستودع فرعي جديد</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-right">
              <thead className="bg-gray-50 border-b border-gray-100">
                <tr>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wide">اسم المستودع</th>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wide">النوع</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {warehouses.map((wh) => (
                  <tr key={wh.id} className="hover:bg-amber-50/30 transition-colors">
                    <td className="px-6 py-4">
                      <div className="flex items-center gap-2">
                        <div className="w-2 h-2 rounded-full bg-green-500 flex-shrink-0" />
                        <span className="font-semibold text-gray-900">{wh.name}</span>
                      </div>
                    </td>
                    <td className="px-6 py-4">
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-medium bg-green-100 text-green-700">
                        <Warehouse className="w-3.5 h-3.5" /> فرعي
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showCreateModal && (
        <CreateSubWarehouseModal
          onClose={() => setShowCreateModal(false)}
          onSuccess={() => { setShowCreateModal(false); fetchWarehouses(); }}
        />
      )}
    </div>
  );
}

// ── Create Sub-Warehouse Modal ───────────────────────────────────────────────

function CreateSubWarehouseModal({
  onClose,
  onSuccess,
}: {
  onClose: () => void;
  onSuccess: (result: SubWarehouseResponse) => void;
}) {
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [nameError, setNameError] = useState('');
  const [successResult, setSuccessResult] = useState<SubWarehouseResponse | null>(null);

  const validate = (): boolean => {
    if (!name.trim()) { setNameError('اسم المستودع مطلوب'); return false; }
    setNameError('');
    return true;
  };

  const handleSubmit = async () => {
    if (!validate()) return;
    try {
      setSubmitting(true);
      const payload: CreateSubWarehousePayload = { name: name.trim() };
      const result = await warehouseManagementApi.createSubWarehouse(payload);
      setSuccessResult(result);
      toast.success(`تم إنشاء المستودع "${result.name}" — تمت تهيئة ${result.stockLevelsSeedCount} مستوى مخزون`);
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (successResult) {
    return (
      <div className="fixed inset-0 bg-black/50 backdrop-blur-sm flex items-center justify-center z-50 p-4" dir="rtl">
        <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full overflow-hidden animate-in zoom-in-95 duration-200">
          <div className="bg-green-50 p-8 flex flex-col items-center text-center">
            <div className="w-16 h-16 bg-green-100 rounded-full flex items-center justify-center mb-4">
              <CheckCircle2 className="w-9 h-9 text-green-600" />
            </div>
            <h2 className="text-xl font-bold text-gray-900 mb-1">تم إنشاء المستودع</h2>
            <p className="text-gray-500 text-sm">{successResult.name}</p>
          </div>
          <div className="p-6 space-y-3">
            <div className="bg-gray-50 rounded-xl p-4 space-y-2 text-sm">
              <div className="flex justify-between items-center">
                <span className="text-gray-500">مستويات المخزون المُهيَّأة</span>
                <span className="font-medium text-green-600">{successResult.stockLevelsSeedCount} منتج</span>
              </div>
            </div>
          </div>
          <div className="px-6 pb-6">
            <button
              onClick={() => onSuccess(successResult)}
              className="w-full py-3 bg-amber-600 hover:bg-amber-700 text-white rounded-xl font-semibold transition-colors"
            >
              إغلاق
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 bg-black/50 backdrop-blur-sm flex items-center justify-center z-50 p-4" onClick={onClose} dir="rtl">
      <div className="bg-white rounded-2xl shadow-2xl max-w-lg w-full animate-in zoom-in-95 duration-200" onClick={(e) => e.stopPropagation()}>
        {/* Modal header */}
        <div className="px-6 py-5 border-b border-gray-100 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-amber-100 rounded-lg">
              <Warehouse className="w-5 h-5 text-amber-600" />
            </div>
            <h2 className="text-lg font-bold text-gray-900">إضافة مستودع فرعي جديد</h2>
          </div>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5 text-gray-500" />
          </button>
        </div>

        {/* Form */}
        <div className="p-6 space-y-5">
          {/* Info banner */}
          <div className="flex items-start gap-3 bg-blue-50 border border-blue-100 text-blue-700 rounded-xl p-4 text-sm">
            <CheckCircle2 className="w-4 h-4 mt-0.5 flex-shrink-0" />
            <p>سيتم توليد معرّف UUID فريد تلقائياً لهذا المستودع، وستُهيَّأ مستويات المخزون لجميع المنتجات الحالية.</p>
          </div>

          {/* Name — only mandatory field */}
          <div>
            <label className="block text-sm font-semibold text-gray-700 mb-1.5">
              اسم المستودع <span className="text-red-500">*</span>
            </label>
            <input
              id="warehouse-name"
              type="text"
              value={name}
              onChange={(e) => { setName(e.target.value); if (nameError) setNameError(''); }}
              placeholder="مثال: مستودع الشمال الفرعي"
              className={`w-full px-4 py-3 border rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-500 transition-shadow ${nameError ? 'border-red-400 bg-red-50' : 'border-gray-200'}`}
            />
            {nameError && <p className="text-red-500 text-xs mt-1">{nameError}</p>}
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3">
          <button
            onClick={onClose}
            disabled={submitting}
            className="px-6 py-2.5 border border-gray-200 rounded-xl text-gray-700 hover:bg-gray-50 transition-colors disabled:opacity-50"
          >
            إلغاء
          </button>
          <button
            id="create-warehouse-submit"
            onClick={handleSubmit}
            disabled={submitting}
            className="px-6 py-2.5 bg-amber-600 hover:bg-amber-700 text-white rounded-xl font-semibold transition-colors disabled:opacity-50 flex items-center gap-2 shadow-sm"
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            {submitting ? 'جاري الإنشاء...' : 'إنشاء المستودع'}
          </button>
        </div>
      </div>
    </div>
  );
}
