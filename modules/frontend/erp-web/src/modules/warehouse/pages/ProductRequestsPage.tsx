import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '../../inventory/components/ui/card';
import { Button } from '../../inventory/components/ui/button';
import { PackageOpen, ArrowRightCircle, CheckCircle2, Loader2, Inbox } from 'lucide-react';
import { productRequestsApi, ProductAdditionRequestDTO } from '../api/warehouseApi';
import { toast } from 'sonner';
import { CreateProductDialog } from '../components/CreateProductDialog';

export const ProductRequestsPage: React.FC = () => {
  const [requests, setRequests] = useState<ProductAdditionRequestDTO[]>([]);
  const [loading, setLoading] = useState(false);
  const [activeLocationId, setActiveLocationId] = useState<string>('');
  
  // State for Create Product Dialog
  const [showCreateDialog, setShowCreateDialog] = useState(false);
  const [selectedRequest, setSelectedRequest] = useState<ProductAdditionRequestDTO | null>(null);

  const MAIN_WAREHOUSE_ID = '11111111-1111-1111-1111-111111111111';
  const isMainWarehouse = activeLocationId === MAIN_WAREHOUSE_ID;

  useEffect(() => {
    // Ideally from auth context, using localStorage for demo
    const locId = localStorage.getItem('active_warehouse_id') || '11111111-1111-1111-1111-111111111111';
    setActiveLocationId(locId);
    fetchRequests(locId);
  }, []);

  const fetchRequests = async (locId: string) => {
    setLoading(true);
    try {
      const data = await productRequestsApi.getAssignedRequests(locId);
      setRequests(data);
    } catch (error) {
      toast.error('Failed to load product requests');
    } finally {
      setLoading(false);
    }
  };

  const handleForward = async (id: number) => {
    try {
      await productRequestsApi.forwardRequest(id, activeLocationId);
      toast.success('تم تحويل الطلب إلى المستودع الرئيسي');
      fetchRequests(activeLocationId);
    } catch (error: any) {
      toast.error(error?.response?.data?.message || 'فشل في تحويل الطلب');
    }
  };

  const handleApproveClick = (request: ProductAdditionRequestDTO) => {
    setSelectedRequest(request);
    setShowCreateDialog(true);
  };

  const handleApproveSuccess = async (productId: string) => {
    if (!selectedRequest) return;
    try {
      await productRequestsApi.approveRequest(selectedRequest.id, activeLocationId, productId);
      toast.success('تمت الموافقة وتم إنشاء الصنف وربطه في النظام');
      fetchRequests(activeLocationId);
      setShowCreateDialog(false);
      setSelectedRequest(null);
    } catch (error: any) {
      toast.error(error?.response?.data?.message || 'فشل في الموافقة، تأكد من صلاحياتك كمستودع رئيسي');
    }
  };

  const handleStandaloneCreateSuccess = () => {
    // A standalone product was created directly by Main Warehouse
    setShowCreateDialog(false);
    toast.success('تم إضافة المنتج الجديد بنجاح إلى النظام');
  };

  return (
    <div className="p-6 space-y-6 animate-in fade-in duration-500" dir="rtl">
      <div className="flex justify-between items-center bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
        <div className="flex items-center gap-3">
          <div className="p-3 bg-indigo-50 text-indigo-600 rounded-xl">
            <PackageOpen className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">طلبات إضافة الأصناف</h1>
            <p className="text-sm text-gray-500 mt-1">إدارة واعتماد طلبات الأصناف الجديدة الواردة من الفروع</p>
          </div>
        </div>
        
        {isMainWarehouse && (
          <Button 
            onClick={() => {
              setSelectedRequest(null);
              setShowCreateDialog(true);
            }} 
            className="bg-indigo-600 hover:bg-indigo-700 text-white font-semibold flex items-center gap-2"
          >
            <PackageOpen className="w-5 h-5" />
            إضافة منتج
          </Button>
        )}
      </div>

      <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
        <CardContent className="p-0">
          <table className="w-full text-sm text-right">
            <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
              <tr>
                <th className="px-6 py-4">رقم الطلب</th>
                <th className="px-6 py-4">اسم الصنف المقترح</th>
                <th className="px-6 py-4">الفرع الطالب</th>
                <th className="px-6 py-4">تاريخ الطلب</th>
                <th className="px-6 py-4">الحالة</th>
                <th className="px-6 py-4 text-center">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50 bg-white">
              {loading ? (
                <tr>
                  <td colSpan={6} className="text-center py-12">
                    <div className="flex flex-col items-center justify-center text-gray-400">
                      <Loader2 className="w-8 h-8 animate-spin mb-3 text-indigo-600" />
                      <p>جاري تحميل الطلبات...</p>
                    </div>
                  </td>
                </tr>
              ) : requests.length === 0 ? (
                <tr>
                  <td colSpan={6} className="text-center py-12">
                    <div className="flex flex-col items-center justify-center text-gray-400">
                      <Inbox className="w-12 h-12 mb-3 text-gray-300" />
                      <p className="text-lg font-medium text-gray-500">لا توجد طلبات معلقة</p>
                    </div>
                  </td>
                </tr>
              ) : (
                requests.map(r => (
                  <tr key={r.id} className="hover:bg-indigo-50/30 transition-colors">
                    <td className="px-6 py-4 font-semibold text-gray-900">#{r.id}</td>
                    <td className="px-6 py-4 font-bold text-indigo-700">{r.requestedName}</td>
                    <td className="px-6 py-4 text-gray-600">{r.requestingLocationName || 'غير معروف'}</td>
                    <td className="px-6 py-4 text-gray-600">
                      {new Date(r.createdAt).toLocaleDateString('ar-EG')}
                    </td>
                    <td className="px-6 py-4">
                      <span className={`px-3 py-1 rounded-full text-xs font-medium ${
                        r.status === 'APPROVED' ? 'bg-green-100 text-green-800' :
                        r.status === 'FORWARDED' ? 'bg-blue-100 text-blue-800' :
                        'bg-yellow-100 text-yellow-800'
                      }`}>
                        {r.status === 'PENDING' ? 'قيد المراجعة' :
                         r.status === 'FORWARDED' ? 'محول للرئيسي' :
                         r.status === 'APPROVED' ? 'تمت الموافقة' : r.status}
                      </span>
                    </td>
                    <td className="px-6 py-4 flex justify-center gap-2">
                      {r.status !== 'APPROVED' && (
                        <>
                          <Button 
                            variant="outline" 
                            size="sm" 
                            onClick={() => handleForward(r.id)}
                            className="text-blue-600 border-blue-200 hover:bg-blue-50"
                            title="تحويل الطلب للمستودع الرئيسي (إذا كنت مستودعاً فرعياً)"
                          >
                            <ArrowRightCircle className="w-4 h-4 ml-1" />
                            تحويل للرئيسي
                          </Button>
                          <Button 
                            size="sm" 
                            onClick={() => handleApproveClick(r)}
                            className="bg-green-600 hover:bg-green-700 text-white"
                            title="اعتماد الصنف (فقط للمستودع الرئيسي)"
                          >
                            <CheckCircle2 className="w-4 h-4 ml-1" />
                            اعتماد الصنف
                          </Button>
                        </>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </CardContent>
      </Card>

      {/* Product Creation Modal */}
      {showCreateDialog && (
        <CreateProductDialog 
          initialName={selectedRequest?.requestedName || ''}
          onClose={() => {
            setShowCreateDialog(false);
            setSelectedRequest(null);
          }}
          onSuccess={selectedRequest ? handleApproveSuccess : handleStandaloneCreateSuccess}
        />
      )}
    </div>
  );
};
