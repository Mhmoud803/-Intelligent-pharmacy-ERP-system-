import { useState, useEffect, useCallback } from 'react';
import {
  Building2,
  Plus,
  Loader2,
  AlertCircle,
  X,
} from 'lucide-react';
import { toast } from 'sonner';
import { useAuth } from '../../auth/AuthContext';
import { warehouseBranchesApi, WarehouseBranchDto } from '../api/warehouseApi';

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

export default function WarehouseBranchesPage() {
  const [branches, setBranches] = useState<WarehouseBranchDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const { locationId } = useAuth();
  
  // Get active warehouse ID from auth context or fallback
  const activeWarehouseId = locationId;

  const fetchBranches = useCallback(async () => {
    if (!activeWarehouseId) {
        setLoading(false);
        setError("لا يوجد مستودع نشط حالياً");
        return;
    }
    
    try {
      setLoading(true);
      setError(null);
      const data = await warehouseBranchesApi.getBranches(activeWarehouseId);
      setBranches(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = getErrorMessage(err);
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, [activeWarehouseId]);

  useEffect(() => { fetchBranches(); }, [fetchBranches]);

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">إدارة الفروع</h1>
          <p className="text-gray-500 mt-1">فروع الصيدليات المتصلة بالمستودع</p>
        </div>
        <button
          onClick={() => setShowCreateModal(true)}
          className="flex items-center gap-2 bg-amber-600 hover:bg-amber-700 text-white px-4 py-2.5 rounded-lg transition-colors font-medium"
        >
          <Plus className="w-5 h-5" />
          <span>إضافة فرع جديد</span>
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
            <button onClick={fetchBranches} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700">
              إعادة المحاولة
            </button>
          </div>
        ) : branches.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Building2 className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد فروع</p>
            <p className="text-sm mt-1">ابدأ بإضافة فرع جديد</p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">اسم الفرع</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم الفرع (Location ID)</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">رقم الكاشير (POS ID)</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">تاريخ الإنشاء</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {branches.map((branch) => (
                <tr key={branch.branchId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 text-sm font-semibold text-gray-900">{branch.branchName}</td>
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">{branch.branchId}</td>
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">{branch.posId || '—'}</td>
                  <td className="px-6 py-4 text-sm text-gray-500">{formatDate(branch.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {showCreateModal && (
        <CreateBranchModal
          activeWarehouseId={activeWarehouseId}
          onClose={() => setShowCreateModal(false)}
          onSuccess={() => { setShowCreateModal(false); fetchBranches(); }}
        />
      )}
    </div>
  );
}

// ── Create Branch Modal ───────────────────────────────────

function CreateBranchModal({
  activeWarehouseId,
  onClose,
  onSuccess,
}: {
  activeWarehouseId: string | undefined;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const validate = (): boolean => {
    if (!name.trim()) {
        setError('هذا الحقل مطلوب');
        return false;
    }
    setError('');
    return true;
  };

  const handleSubmit = async () => {
    if (!validate()) return;
    if (!activeWarehouseId) {
        toast.error("Warehouse ID missing");
        return;
    }

    try {
      setSubmitting(true);
      
      await warehouseBranchesApi.createBranch(activeWarehouseId, name.trim());
      
      toast.success('تم إنشاء الفرع بنجاح');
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
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
          <h2 className="text-xl font-semibold">إضافة فرع جديد</h2>
          <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>
        <div className="p-6 space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">اسم الفرع <span className="text-red-500">*</span></label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="مثال: صيدلية الفرع الشمالي"
              className={`w-full px-4 py-2.5 border rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 ${error ? 'border-red-400' : 'border-gray-200'}`}
            />
            {error && <p className="text-red-500 text-xs mt-1">{error}</p>}
          </div>
        </div>
        <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3">
          <button onClick={onClose} disabled={submitting} className="px-6 py-2.5 border border-gray-200 rounded-lg text-gray-700 hover:bg-gray-50 transition-colors">
            إلغاء
          </button>
          <button
            onClick={handleSubmit}
            disabled={submitting}
            className="px-6 py-2.5 bg-amber-600 text-white rounded-lg hover:bg-amber-700 transition-colors disabled:opacity-50 flex items-center gap-2"
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            حفظ
          </button>
        </div>
      </div>
    </div>
  );
}
