import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '../../inventory/components/ui/card';
import { Button } from '../../inventory/components/ui/button';
import { RotateCcw, AlertTriangle, CheckCircle2, Loader2, Inbox, Undo2, Plus, X } from 'lucide-react';
import { toast } from 'sonner';
import apiClient from '../api/warehouseApi';
import { useForm, useFieldArray } from 'react-hook-form';

export interface ReturnedTransferDTO {
  id: number;
  productId: string;
  productName: string;
  sourceWarehouseId: number;
  destinationInventoryId: string;
  destinationLocationName?: string;
  quantityTransferred?: number;
  transferredQty?: number;
  status: string;
  transferDate: string;
}

export const WarehouseReturnsPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'pending' | 'manual'>('pending');
  const [transfers, setTransfers] = useState<ReturnedTransferDTO[]>([]);
  const [loading, setLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState<number | null>(null);

  const fetchTransfers = async () => {
    setLoading(true);
    try {
      const { data } = await apiClient.get<ReturnedTransferDTO[]>('/warehouse/returns/pending-transfers');
      setTransfers(data || []);
    } catch (error: any) {
      toast.error('فشل في جلب المرتجعات قيد الانتظار');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (activeTab === 'pending') {
      fetchTransfers();
    }
  }, [activeTab]);

  const handleProcess = async (transferId: number, isManuallyDamaged: boolean) => {
    setActionLoading(transferId);
    try {
      await apiClient.post(`/warehouse/returns/${transferId}/process`, { isManuallyDamaged });
      toast.success(isManuallyDamaged ? 'تم تسجيل الكمية كـ تالف' : 'تم استرجاع الكمية للمخزن السليم');
      setTransfers(prev => prev.filter(t => t.id !== transferId));
    } catch (error: any) {
      toast.error(error?.response?.data?.message || 'حدث خطأ أثناء معالجة المرتجع');
    } finally {
      setActionLoading(null);
    }
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-500" dir="rtl">
      <div className="flex justify-between items-center bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
        <div className="flex items-center gap-3">
          <div className="p-3 bg-red-50 text-red-600 rounded-xl">
            <RotateCcw className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">معالجة المرتجعات</h1>
            <p className="text-sm text-gray-500 mt-1">فحص الشحنات المرفوضة من الفروع وإعادة توجيهها للمخزون أو التالف</p>
          </div>
        </div>
      </div>

      <div className="flex gap-4 border-b border-gray-200">
        <button
          onClick={() => setActiveTab('pending')}
          className={`pb-4 px-2 font-medium text-sm transition-colors relative ${activeTab === 'pending' ? 'text-amber-600' : 'text-gray-500 hover:text-gray-700'}`}
        >
          الشحنات المرفوضة
          {activeTab === 'pending' && <span className="absolute bottom-0 left-0 w-full h-0.5 bg-amber-600 rounded-t-full"></span>}
        </button>
      </div>

      {activeTab === 'pending' && (
        <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
          <CardContent className="p-0">
            <div className="overflow-x-auto">
              <table className="w-full text-sm text-right">
                <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
                  <tr>
                    <th className="px-6 py-4">رقم التحويل</th>
                    <th className="px-6 py-4">الصنف</th>
                    <th className="px-6 py-4">الفرع الرافض (الموقع)</th>
                    <th className="px-6 py-4">الكمية المرتجعة</th>
                    <th className="px-6 py-4">تاريخ التحويل</th>
                    <th className="px-6 py-4 text-center">الفحص والإجراءات</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-50 bg-white">
                  {loading ? (
                    <tr>
                      <td colSpan={6} className="text-center py-12">
                        <div className="flex flex-col items-center justify-center text-gray-400">
                          <Loader2 className="w-8 h-8 animate-spin mb-3 text-amber-600" />
                          <p>جاري تحميل المرتجعات...</p>
                        </div>
                      </td>
                    </tr>
                  ) : transfers.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="text-center py-12">
                        <div className="flex flex-col items-center justify-center text-gray-400">
                          <Inbox className="w-12 h-12 mb-3 text-gray-300" />
                          <p className="text-lg font-medium text-gray-500">لا توجد شحنات مرفوضة حالياً</p>
                        </div>
                      </td>
                    </tr>
                  ) : (
                    transfers.map(t => (
                      <tr key={t.id} className="hover:bg-red-50/30 transition-colors">
                        <td className="px-6 py-4 font-semibold text-gray-900">TR-{t.id}</td>
                        <td className="px-6 py-4 font-bold text-gray-900">{t.productName}</td>
                        <td className="px-6 py-4 text-gray-600">{t.destinationLocationName || t.destinationInventoryId}</td>
                        <td className="px-6 py-4 text-red-600 font-bold">{t.transferredQty || t.quantityTransferred} <span className="font-normal text-gray-500">وحدة</span></td>
                        <td className="px-6 py-4 text-gray-600">{t.transferDate}</td>
                        <td className="px-6 py-4 flex justify-center gap-2">
                          <Button 
                            size="sm" 
                            onClick={() => handleProcess(t.id, false)}
                            disabled={actionLoading === t.id}
                            className="bg-green-600 hover:bg-green-700 text-white shadow-sm"
                          >
                            {actionLoading === t.id ? <Loader2 className="w-4 h-4 animate-spin ml-1" /> : <CheckCircle2 className="w-4 h-4 ml-1" />}
                            قبول سليم للمخزن
                          </Button>
                          <Button 
                            size="sm" 
                            variant="destructive"
                            onClick={() => handleProcess(t.id, true)}
                            disabled={actionLoading === t.id}
                            className="bg-red-600 hover:bg-red-700 text-white shadow-sm"
                          >
                            {actionLoading === t.id ? <Loader2 className="w-4 h-4 animate-spin ml-1" /> : <AlertTriangle className="w-4 h-4 ml-1" />}
                            إعدام كـ تالف
                          </Button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  );
};
