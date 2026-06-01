import React, { useEffect, useState, useMemo } from 'react';
import { batchesApi as inventoryBatchesApi } from '../lib/api/batches';

import { AlertCircle, Calendar, Clock, Package } from 'lucide-react';
import { format, differenceInDays } from 'date-fns';
import { ar } from 'date-fns/locale';
import { useAuth } from '../../auth/AuthContext';

interface InventoryBatch {
  id: string;
  batchNumber: string;
  productName: string;
  quantity: number;
  expiryDate: string;
  supplierId?: number;
}

export default function InventoryBatchesReadOnlyPage() {
  const { locationId: activeLocationId } = useAuth();
  const [batches, setBatches] = useState<InventoryBatch[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchBatches = async () => {
      if (!activeLocationId) {
        setBatches([]);
        setLoading(false);
        return;
      }

      try {
        setLoading(true);
        const data = await inventoryBatchesApi.getActiveBatchesByLocation(activeLocationId);
        setBatches(data);
        setError(null);
      } catch (err) {
        console.error('Failed to fetch batches:', err);
        setError('تعذر تحميل بيانات التشغيلات');
      } finally {
        setLoading(false);
      }
    };
    fetchBatches();
  }, [activeLocationId]);

  const getExpiryStatus = (expiryDateStr: string) => {
    if (!expiryDateStr) return { text: 'غير محدد', color: 'bg-gray-100 text-gray-800' };
    
    const expiryDate = new Date(expiryDateStr);
    const today = new Date();
    const daysUntilExpiry = differenceInDays(expiryDate, today);

    if (daysUntilExpiry < 0) {
      return { text: 'منتهية', color: 'bg-red-100 text-red-800 border-red-200' };
    } else if (daysUntilExpiry <= 90) {
      return { text: 'قريبة الانتهاء', color: 'bg-orange-100 text-orange-800 border-orange-200' };
    } else {
      return { text: 'صالح / نشط', color: 'bg-emerald-100 text-emerald-800 border-emerald-200' };
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-96">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-emerald-600"></div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="p-4 bg-red-50 text-red-600 rounded-lg flex items-center gap-2">
        <AlertCircle className="w-5 h-5" />
        {error}
      </div>
    );
  }

  return (
    <div className="space-y-6" dir="rtl">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">مراقبة تشغيلات المخزون</h1>
          <p className="text-gray-500 mt-1">عرض حالة التشغيلات الفعالة والكميات وتواريخ الصلاحية</p>
        </div>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-right">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="px-6 py-4 text-sm font-semibold text-gray-900">رقم التشغيلة</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-900">اسم المنتج</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-900">الكمية المتاحة</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-900">تاريخ الصلاحية</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-900">حالة الصلاحية</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {!activeLocationId ? (
                <tr>
                  <td colSpan={5} className="px-6 py-8 text-center text-gray-500">
                    <AlertCircle className="w-8 h-8 mx-auto mb-2 text-red-400" />
                    لا يوجد فرع نشط محدد
                  </td>
                </tr>
              ) : batches.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-6 py-8 text-center text-gray-500">
                    <Package className="w-8 h-8 mx-auto mb-2 text-gray-400" />
                    لا توجد تشغيلات فعالة في هذا المخزن
                  </td>
                </tr>
              ) : (
                batches.map((batch) => {
                  const status = getExpiryStatus(batch.expiryDate);
                  return (
                    <tr key={batch.id} className="hover:bg-gray-50 transition-colors">
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">
                        {batch.batchNumber || '-'}
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-600">
                        {batch.productName}
                      </td>
                      <td className="px-6 py-4 text-sm font-medium text-gray-900">
                        {batch.quantity}
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-600 flex items-center gap-2">
                        <Calendar className="w-4 h-4 text-gray-400" />
                        {batch.expiryDate ? format(new Date(batch.expiryDate), 'PPP', { locale: ar }) : '-'}
                      </td>
                      <td className="px-6 py-4">
                        <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border ${status.color}`}>
                          <Clock className="w-3.5 h-3.5" />
                          {status.text}
                        </span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
