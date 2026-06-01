import React, { useState, useEffect } from 'react';
import { useForm, useFieldArray } from 'react-hook-form';
import { Card, CardContent, CardHeader, CardTitle } from '../../inventory/components/ui/card';
import { purchaseReturnAPI, PurchaseReturn } from '../services/api';
import { Button } from '../../inventory/components/ui/button';
import { Plus, Undo2, Loader2, Inbox, Info, Trash2, X } from 'lucide-react';

export const PurchaseReturnsPage: React.FC = () => {
  const [returns, setReturns] = useState<PurchaseReturn[]>([]);
  const [loading, setLoading] = useState(false);
  const [showModal, setShowModal] = useState(false);

  const { register, control, handleSubmit, reset } = useForm<PurchaseReturn>({
    defaultValues: {
      poId: undefined,
      supplierId: undefined,
      reason: '',
      items: [{ productId: '', locationId: '', quantity: 1 }]
    }
  });

  const { fields, append, remove } = useFieldArray({
    control,
    name: 'items'
  });

  const fetchReturns = async () => {
    setLoading(true);
    try {
      const data = await purchaseReturnAPI.getAll();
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

  const onSubmit = async (data: PurchaseReturn) => {
    try {
      data.poId = Number(data.poId);
      data.supplierId = Number(data.supplierId);
      data.items = data.items.map(item => ({
        ...item,
        quantity: Number(item.quantity)
      }));
      
      await purchaseReturnAPI.create(data);
      setShowModal(false);
      reset();
      fetchReturns();
    } catch (error) {
      console.error('Failed to create return:', error);
      alert('فشل في إنشاء المرتجع. يرجى مراجعة وحدة التحكم.');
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
            <h1 className="text-2xl font-bold text-gray-900">مرتجعات المشتريات</h1>
            <p className="text-sm text-gray-500 mt-1">إدارة مرتجعات الموردين وتتبع الأرصدة</p>
          </div>
        </div>
        <Button 
          onClick={() => setShowModal(true)}
          className="bg-blue-600 hover:bg-blue-700 text-white gap-2 px-6 py-5 rounded-xl shadow-md hover:shadow-lg transition-all"
        >
          <Plus className="w-5 h-5" />
          إنشاء مرتجع جديد
        </Button>
      </div>

      <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
        <CardContent className="p-0">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-right">
              <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
                <tr>
                  <th className="px-6 py-4">رقم المرتجع</th>
                  <th className="px-6 py-4">أمر الشراء (PO)</th>
                  <th className="px-6 py-4">المورد</th>
                  <th className="px-6 py-4">التاريخ</th>
                  <th className="px-6 py-4">الحالة</th>
                  <th className="px-6 py-4">السبب</th>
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
                        <p className="text-lg font-medium text-gray-500">لا توجد مرتجعات مسجلة</p>
                        <p className="text-sm mt-1">يمكنك إضافة مرتجع جديد بالنقر على "إنشاء مرتجع جديد"</p>
                      </div>
                    </td>
                  </tr>
                ) : (
                  returns.map(r => (
                    <tr key={r.id} className="hover:bg-blue-50/50 transition-colors">
                      <td className="px-6 py-4 font-semibold text-gray-900">#{r.id}</td>
                      <td className="px-6 py-4 text-gray-600">{r.poId || '—'}</td>
                      <td className="px-6 py-4 text-gray-600">{r.supplierId}</td>
                      <td className="px-6 py-4 text-gray-600">{r.returnDate}</td>
                      <td className="px-6 py-4">
                        <span className="px-3 py-1 bg-green-100 text-green-800 rounded-full text-xs font-medium">
                          {r.status === 'COMPLETED' ? 'مكتمل' : r.status}
                        </span>
                      </td>
                      <td className="px-6 py-4 text-gray-500 max-w-xs truncate" title={r.reason}>
                        {r.reason || '—'}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>

      {showModal && (
        <div className="fixed inset-0 bg-gray-900/40 backdrop-blur-sm flex items-center justify-center z-50 p-4 animate-in fade-in">
          <Card className="w-full max-w-2xl max-h-[90vh] overflow-y-auto rounded-2xl shadow-2xl border-0">
            <CardHeader className="border-b border-gray-100 bg-gray-50/50 p-6 sticky top-0 z-10 flex flex-row items-center justify-between">
              <div>
                <CardTitle className="text-xl font-bold text-gray-900">إنشاء مرتجع مشتريات</CardTitle>
                <p className="text-sm text-gray-500 mt-1">أدخل تفاصيل المرتجع والأصناف التي سيتم إرجاعها للمورد</p>
              </div>
              <button 
                onClick={() => setShowModal(false)}
                className="p-2 hover:bg-gray-200 rounded-full transition-colors"
              >
                <X className="w-5 h-5 text-gray-500" />
              </button>
            </CardHeader>
            <CardContent className="p-6">
              <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
                
                <div className="grid grid-cols-2 gap-5">
                  <div className="space-y-2">
                    <label className="text-sm font-medium text-gray-700">رقم أمر الشراء (PO)</label>
                    <input 
                      type="number" 
                      placeholder="اختياري"
                      {...register('poId')} 
                      className="w-full border border-gray-200 rounded-xl p-3 focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none transition-all" 
                    />
                  </div>
                  <div className="space-y-2">
                    <label className="text-sm font-medium text-gray-700">رقم المورد <span className="text-red-500">*</span></label>
                    <input 
                      type="number" 
                      placeholder="مثال: 12"
                      {...register('supplierId', { required: true })} 
                      className="w-full border border-gray-200 rounded-xl p-3 focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none transition-all" 
                    />
                  </div>
                </div>
                
                <div className="space-y-2">
                  <label className="text-sm font-medium text-gray-700">سبب الإرجاع <span className="text-red-500">*</span></label>
                  <textarea 
                    rows={3}
                    placeholder="يرجى كتابة سبب الإرجاع بالتفصيل..."
                    {...register('reason', { required: true })} 
                    className="w-full border border-gray-200 rounded-xl p-3 focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none transition-all resize-none" 
                  />
                </div>

                <div className="bg-blue-50 rounded-xl p-4 flex gap-3 border border-blue-100">
                  <Info className="w-5 h-5 text-blue-600 flex-shrink-0 mt-0.5" />
                  <p className="text-sm text-blue-800 leading-relaxed">
                    ملاحظة: بمجرد تأكيد هذا المرتجع، سيتم إنقاص الكمية المحددة تلقائياً من مخزون الموقع المحدد.
                  </p>
                </div>

                <div className="space-y-4">
                  <div className="flex justify-between items-center pb-2 border-b border-gray-100">
                    <h3 className="font-bold text-gray-900 flex items-center gap-2">
                      <Plus className="w-4 h-4 text-blue-600" />
                      الأصناف المرتجعة
                    </h3>
                    <Button 
                      type="button" 
                      variant="outline" 
                      size="sm" 
                      onClick={() => append({ productId: '', locationId: '', quantity: 1 })}
                      className="text-blue-600 border-blue-200 hover:bg-blue-50 rounded-lg"
                    >
                      إضافة صنف
                    </Button>
                  </div>
                  
                  <div className="space-y-3">
                    {fields.map((field, index) => (
                      <div key={field.id} className="grid grid-cols-12 gap-3 items-start bg-gray-50 border border-gray-100 p-4 rounded-xl">
                        <div className="col-span-12 md:col-span-5 space-y-1.5">
                          <label className="text-xs font-medium text-gray-500">معرف المنتج (UUID)</label>
                          <input 
                            placeholder="ed9...e43" 
                            {...register(`items.${index}.productId`, { required: true })} 
                            className="w-full border border-gray-200 rounded-lg p-2.5 text-sm focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none font-mono" 
                          />
                        </div>
                        <div className="col-span-12 md:col-span-4 space-y-1.5">
                          <label className="text-xs font-medium text-gray-500">موقع التخزين (UUID)</label>
                          <input 
                            placeholder="f1a...c99" 
                            {...register(`items.${index}.locationId`, { required: true })} 
                            className="w-full border border-gray-200 rounded-lg p-2.5 text-sm focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none font-mono" 
                          />
                        </div>
                        <div className="col-span-8 md:col-span-2 space-y-1.5">
                          <label className="text-xs font-medium text-gray-500">الكمية</label>
                          <input 
                            type="number" 
                            min="1" 
                            {...register(`items.${index}.quantity`, { required: true, min: 1 })} 
                            className="w-full border border-gray-200 rounded-lg p-2.5 text-sm focus:ring-2 focus:ring-blue-500 focus:border-blue-500 outline-none" 
                          />
                        </div>
                        <div className="col-span-4 md:col-span-1 flex items-end justify-end h-full pt-6">
                          <button 
                            type="button" 
                            onClick={() => remove(index)} 
                            className="text-red-500 hover:text-red-700 hover:bg-red-50 p-2 rounded-lg transition-colors"
                            title="حذف الصنف"
                          >
                            <Trash2 className="w-5 h-5" />
                          </button>
                        </div>
                      </div>
                    ))}
                    {fields.length === 0 && (
                      <div className="text-center py-6 text-sm text-gray-500 bg-gray-50 border border-dashed border-gray-200 rounded-xl">
                        لم يتم إضافة أي أصناف بعد.
                      </div>
                    )}
                  </div>
                </div>

                <div className="flex justify-end gap-3 pt-6 border-t border-gray-100">
                  <Button 
                    type="button" 
                    variant="outline" 
                    onClick={() => setShowModal(false)}
                    className="px-6 py-2.5 rounded-xl text-gray-600 hover:bg-gray-50"
                  >
                    إلغاء
                  </Button>
                  <Button 
                    type="submit"
                    className="bg-blue-600 hover:bg-blue-700 text-white px-6 py-2.5 rounded-xl shadow-md"
                  >
                    تأكيد المرتجع
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
};
