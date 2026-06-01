import React, { useEffect, useState } from 'react';
import { ClipboardX, Loader2, AlertCircle, RefreshCw, ShoppingCart } from 'lucide-react';
import { toast } from 'sonner';
import { purchaseOrdersApi } from '../../warehouse/api/warehouseApi';
import apiClient from '../services/api';

interface POItemDTO {
  lineId: number;
  poId: number;
  productId: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

interface PODTO {
  poId: number;
  poNumber: string;
  orderDate: string;
  totalAmount: number;
  status: string;
  supplierName: string;
  items: POItemDTO[];
  itemsCount: number;
  grandTotal: number;
}

export default function SupplierReturnsPage() {
  const [returns, setReturns] = useState<PODTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchReturns = async () => {
    try {
      setLoading(true);
      setError(null);
      const { data } = await apiClient.get<PODTO[]>('/purchases/orders/returned');
      setReturns(Array.isArray(data) ? data : []);
    } catch (err: any) {
      const msg = err?.response?.data?.message || err?.message || 'تعذر جلب بيانات المرتجعات';
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReturns();
  }, []);

  return (
    <div className="space-y-6" dir="rtl">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 flex items-center gap-2">
            <ClipboardX className="h-7 w-7 text-rose-600" />
            أوامر الشراء المرفوضة (مرتجعات الموردين)
          </h1>
          <p className="text-slate-500 mt-1">
            سجل بأوامر الشراء التي تم رفضها وإعادتها للموردين بواسطة قسم الاستلام في المستودع.
          </p>
        </div>
        <button
          onClick={fetchReturns}
          className="flex items-center gap-2 text-slate-600 hover:text-slate-900 px-4 py-2.5 border border-slate-200 rounded-xl hover:bg-slate-50 transition-colors bg-white shadow-sm"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          تحديث
        </button>
      </div>

      {/* Content */}
      <div className="bg-white rounded-2xl shadow-sm border border-slate-200 overflow-hidden">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-20 text-slate-400">
            <Loader2 className="w-10 h-10 animate-spin mb-4 text-rose-500" />
            <p className="text-lg">جاري التحميل...</p>
          </div>
        ) : error ? (
          <div className="flex flex-col items-center justify-center py-20 text-rose-500">
            <AlertCircle className="w-10 h-10 mb-4" />
            <p className="text-lg font-medium">حدث خطأ</p>
            <p className="text-sm mt-1">{error}</p>
            <button onClick={fetchReturns} className="mt-4 px-5 py-2.5 bg-rose-600 text-white rounded-xl hover:bg-rose-700 transition-colors">
              إعادة المحاولة
            </button>
          </div>
        ) : returns.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-20 text-slate-400">
            <ShoppingCart className="w-12 h-12 mb-4 opacity-50" />
            <p className="text-lg font-medium text-slate-700">لا توجد أوامر شراء مرفوضة</p>
            <p className="text-sm mt-1">لم يتم رفض أي شحنات وإعادتها للموردين مؤخراً.</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-right">
              <thead className="bg-slate-50/80 border-b border-slate-200">
                <tr>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">رقم الطلب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">المورد</th>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">تاريخ الطلب</th>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">عدد الأصناف</th>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">المبلغ الإجمالي</th>
                  <th className="px-6 py-4 text-sm font-semibold text-slate-600">الحالة</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {returns.map((po) => (
                  <tr key={po.poId} className="hover:bg-slate-50 transition-colors">
                    <td className="px-6 py-4 text-sm font-semibold text-slate-900">{po.poNumber || `PO-${po.poId}`}</td>
                    <td className="px-6 py-4 text-sm font-bold text-slate-700">{po.supplierName}</td>
                    <td className="px-6 py-4 text-sm text-slate-500">{po.orderDate}</td>
                    <td className="px-6 py-4 text-sm font-medium text-slate-700">{po.itemsCount || po.items?.length || 0}</td>
                    <td className="px-6 py-4 text-sm font-bold text-slate-900">EGP {po.grandTotal?.toLocaleString() || po.totalAmount?.toLocaleString() || '0'}</td>
                    <td className="px-6 py-4">
                      <span className="inline-flex items-center rounded-full bg-rose-50 px-3 py-1 text-xs font-semibold text-rose-700 ring-1 ring-inset ring-rose-600/20">
                        مرتجع للمورد
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
