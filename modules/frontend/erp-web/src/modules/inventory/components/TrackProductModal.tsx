import React, { useState } from 'react';
import { X, Loader2, PlusCircle } from 'lucide-react';
import { toast } from 'sonner';
import apiClient from '../lib/api/client';
import { useAuth } from '../../auth/AuthContext';

interface TrackProductModalProps {
  productId: string;
  productName: string;
  onClose: () => void;
  onSuccess: () => void;
}

export function TrackProductModal({ productId, productName, onClose, onSuccess }: TrackProductModalProps) {
  const [minStockLevel, setMinStockLevel] = useState<number>(0);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const { locationId } = useAuth();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (minStockLevel < 0) {
      toast.error('حد الطلب يجب أن يكون 0 أو أكثر');
      return;
    }

    if (!locationId) {
      toast.error('لم يتم تحديد فرع الصيدلية النشط');
      return;
    }

    setIsSubmitting(true);
    try {
      await apiClient.post('/inventory/local-stock/track', {
        productId,
        locationId,
        minStockLevel
      });
      toast.success('تم إدراج الصنف بنجاح وتعيين الرصيد الافتتاحي بـ 0');
      onSuccess();
      onClose();
    } catch (error: any) {
      toast.error(error?.response?.data?.message || 'حدث خطأ أثناء إدراج الصنف');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" dir="rtl">
      <div className="bg-white rounded-2xl shadow-xl max-w-md w-full overflow-hidden animate-in zoom-in-95 duration-200">
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between bg-blue-50/50">
          <h2 className="text-xl font-bold text-blue-900 flex items-center gap-2">
            <PlusCircle className="w-5 h-5" />
            إدراج للصيدلية
          </h2>
          <button
            onClick={onClose}
            className="p-2 text-gray-500 hover:bg-gray-200 rounded-lg transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="p-6 space-y-6">
            <div>
              <label className="block text-sm font-semibold text-gray-700 mb-2">اسم الصنف</label>
              <input
                type="text"
                value={productName}
                readOnly
                className="w-full px-4 py-2.5 bg-gray-50 border border-gray-200 rounded-lg text-gray-600 font-medium cursor-not-allowed"
              />
            </div>

            <div>
              <label className="block text-sm font-semibold text-gray-700 mb-2">
                حد الطلب (Reorder Point)
              </label>
              <input
                type="number"
                min="0"
                value={minStockLevel}
                onChange={(e) => setMinStockLevel(Number(e.target.value))}
                className="w-full px-4 py-2.5 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 font-bold text-gray-900"
                required
              />
              <p className="text-xs text-gray-500 mt-2">
                سيتم تنبيهك عندما يصل المخزون إلى هذا الحد.
              </p>
            </div>
          </div>

          <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-end gap-3 bg-gray-50">
            <button
              type="button"
              onClick={onClose}
              className="px-6 py-2.5 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-100 font-semibold transition-colors"
            >
              إلغاء
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-6 py-2.5 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:opacity-50 font-bold flex items-center gap-2 shadow-sm"
            >
              {isSubmitting && <Loader2 className="w-4 h-4 animate-spin" />}
              إدراج وتتبع الصنف
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
