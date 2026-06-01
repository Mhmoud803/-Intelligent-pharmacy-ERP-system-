import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '../../inventory/components/ui/card';
import { purchaseOrderAPI, PO } from '../services/api';
import { Button } from '../../inventory/components/ui/button';
import { Undo2, Loader2, Inbox, CheckCircle2, XCircle, RefreshCw } from 'lucide-react';

export const PurchaseReturnsPage: React.FC = () => {
  const [returns, setReturns] = useState<PO[]>([]);
  const [loading, setLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState<number | null>(null);

  const fetchReturns = async () => {
    setLoading(true);
    try {
      const data = await purchaseOrderAPI.getReturnedPOs();
      setReturns(data);
    } catch (error) {
      console.error('Failed to fetch returns:', error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReturns();
  }, []);

  const handleAction = async (poId: number, outcome: 'ACCEPTED' | 'REPLACEMENT' | 'REJECTED') => {
    try {
      setActionLoading(poId);
      await purchaseOrderAPI.handleSupplierReturnResponse(poId, outcome);
      await fetchReturns();
    } catch (error) {
      console.error(`Failed to handle supplier return response for PO ${poId}:`, error);
      alert('فشل في معالجة رد المورد. يرجى مراجعة وحدة التحكم.');
    } finally {
      setActionLoading(null);
    }
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-500">
      <div className="flex justify-between items-center bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
        <div className="flex items-center gap-3">
          <div className="p-3 bg-blue-50 text-blue-600 rounded-xl">
            <Undo2 className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">مرتجعات المشتريات (أوامر مرفوضة)</h1>
            <p className="text-sm text-gray-500 mt-1">متابعة الأوامر المرفوضة من المستودع مع الموردين</p>
          </div>
        </div>
      </div>

      <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
        <CardContent className="p-0">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-right">
              <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
                <tr>
                  <th className="px-6 py-4">أمر الشراء (PO)</th>
                  <th className="px-6 py-4">المورد</th>
                  <th className="px-6 py-4">تاريخ الطلب</th>
                  <th className="px-6 py-4">الحالة</th>
                  <th className="px-6 py-4">عدد الأصناف</th>
                  <th className="px-6 py-4 text-left">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50 bg-white">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12">
                      <div className="flex flex-col items-center justify-center text-gray-400">
                        <Loader2 className="w-8 h-8 animate-spin mb-3 text-blue-600" />
                        <p>جاري تحميل المرتجعات...</p>
                      </div>
                    </td>
                  </tr>
                ) : returns.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12">
                      <div className="flex flex-col items-center justify-center text-gray-400">
                        <Inbox className="w-12 h-12 mb-3 text-gray-300" />
                        <p className="text-lg font-medium text-gray-500">لا توجد أوامر مرفوضة بانتظار الرد</p>
                      </div>
                    </td>
                  </tr>
                ) : (
                  returns.map(po => (
                    <tr key={po.poId} className="hover:bg-blue-50/50 transition-colors">
                      <td className="px-6 py-4 font-semibold text-gray-900">{po.poNumber || po.poId}</td>
                      <td className="px-6 py-4 text-gray-600">{po.supplierName || po.supplierId}</td>
                      <td className="px-6 py-4 text-gray-600">{po.orderDate}</td>
                      <td className="px-6 py-4">
                        <span className="px-3 py-1 bg-yellow-100 text-yellow-800 rounded-full text-xs font-medium">
                          {po.status === 'RETURNED_TO_SUPPLIER' ? 'بانتظار رد المورد' : po.status}
                        </span>
                      </td>
                      <td className="px-6 py-4 text-gray-500">
                        {po.itemsCount || po.items?.length || 0} صنف
                      </td>
                      <td className="px-6 py-4">
                        <div className="flex items-center gap-2">
                          <Button 
                            variant="outline"
                            size="sm"
                            className="text-green-600 border-green-200 hover:bg-green-50 rounded-lg gap-1"
                            onClick={() => handleAction(po.poId, 'ACCEPTED')}
                            disabled={actionLoading === po.poId}
                          >
                            <CheckCircle2 className="w-4 h-4" />
                            يقبل المرتجع (إلغاء)
                          </Button>
                          <Button 
                            variant="outline"
                            size="sm"
                            className="text-blue-600 border-blue-200 hover:bg-blue-50 rounded-lg gap-1"
                            onClick={() => handleAction(po.poId, 'REPLACEMENT')}
                            disabled={actionLoading === po.poId}
                          >
                            <RefreshCw className="w-4 h-4" />
                            إرسال بديل
                          </Button>
                          <Button 
                            variant="outline"
                            size="sm"
                            className="text-red-600 border-red-200 hover:bg-red-50 rounded-lg gap-1"
                            onClick={() => handleAction(po.poId, 'REJECTED')}
                            disabled={actionLoading === po.poId}
                          >
                            <XCircle className="w-4 h-4" />
                            يرفض المرتجع
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>


    </div>
  );
};
