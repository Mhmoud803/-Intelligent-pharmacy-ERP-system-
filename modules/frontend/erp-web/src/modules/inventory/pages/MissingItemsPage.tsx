import React, { useState, useEffect } from 'react';
import { PlusCircle, Search, AlertCircle, CheckCircle, Package } from 'lucide-react';
import { toast } from 'sonner';
import { fetchPendingMissingItems, resolveMissingItem, MissingProductLog } from '../lib/api/missing-items';
import { productsApi } from '../lib/api/products';
import { categoriesApi } from '../lib/api/categories';
import type { Category } from '../lib/api/types';

export default function MissingItemsPage() {
  const [items, setItems] = useState<MissingProductLog[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  
  // Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [selectedItem, setSelectedItem] = useState<MissingProductLog | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  
  // Form State
  const [formData, setFormData] = useState({
    name: '',
    categoryId: '',
    barcode: '',
    scientificName: '',
    cost: '',
    sellingPrice: ''
  });
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    loadItems();
    loadCategories();
  }, []);

  const loadItems = async () => {
    try {
      setIsLoading(true);
      const data = await fetchPendingMissingItems();
      setItems(data);
    } catch (error) {
      toast.error('حدث خطأ أثناء تحميل كراسة النواقص');
    } finally {
      setIsLoading(false);
    }
  };

  const loadCategories = async () => {
    try {
      const data = await categoriesApi.getAll();
      setCategories(data);
    } catch (error) {
      console.error('Failed to load categories', error);
    }
  };

  const openModal = (item: MissingProductLog) => {
    setSelectedItem(item);
    setFormData({
      name: item.requestedName,
      categoryId: '',
      barcode: '',
      scientificName: '',
      cost: '',
      sellingPrice: ''
    });
    setIsModalOpen(true);
  };

  const closeModal = () => {
    setIsModalOpen(false);
    setSelectedItem(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedItem) return;
    
    setIsSubmitting(true);
    try {
      // 1. Create Product
      const newProduct = await productsApi.create({
        name: formData.name,
        barcode: formData.barcode || undefined,
        scientificName: formData.scientificName || undefined,
        cost: formData.cost ? parseInt(formData.cost) : 0,
        sellingPrice: formData.sellingPrice ? parseInt(formData.sellingPrice) : 0,
        isDrug: true,
        controlledSubstance: false,
        safetyStockMin: 10,
        reorderQuantity: 20
      });

      // 2. Attach Category (if selected)
      if (formData.categoryId) {
        await productsApi.addCategory(newProduct.id.toString(), formData.categoryId);
      }

      // 3. Resolve Missing Item Log & Trigger Backend Stock Initialization
      await resolveMissingItem(selectedItem.id, newProduct.id);

      toast.success('تم تعريف الصنف وحل المشكلة بنجاح');
      setItems(items.filter(i => i.id !== selectedItem.id));
      closeModal();
    } catch (error: any) {
      toast.error(error?.response?.data?.message || 'حدث خطأ أثناء تعريف المنتج');
    } finally {
      setIsSubmitting(false);
    }
  };

  const filteredItems = items.filter(item => 
    item.requestedName.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div dir="rtl" className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <AlertCircle className="w-8 h-8 text-amber-500" />
            كراسة النواقص
          </h1>
          <p className="text-gray-500 mt-1">سجل الأصناف المطلوبة غير المتوفرة في النظام</p>
        </div>
      </div>

      {/* Search and Filters */}
      <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 flex gap-4">
        <div className="flex-1 relative">
          <Search className="w-5 h-5 absolute right-3 top-1/2 -translate-y-1/2 text-gray-400" />
          <input
            type="text"
            placeholder="البحث في كراسة النواقص..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-4 pr-10 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>
      </div>

      {/* Main Table */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        {isLoading ? (
          <div className="p-8 text-center text-gray-500">جاري التحميل...</div>
        ) : filteredItems.length === 0 ? (
          <div className="p-12 text-center flex flex-col items-center justify-center">
            <CheckCircle className="w-16 h-16 text-emerald-400 mb-4" />
            <h3 className="text-xl font-bold text-gray-700">كراسة النواقص فارغة</h3>
            <p className="text-gray-500 mt-2">لا توجد أي نواقص معلقة حالياً. تم تلبية جميع طلبات نقاط البيع.</p>
          </div>
        ) : (
          <table className="w-full text-right">
            <thead className="bg-gray-50 border-b border-gray-100">
              <tr>
                <th className="px-6 py-4 text-sm font-semibold text-gray-600">اسم الصنف المطلوب</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-600">الكمية المطلوبة</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-600">تاريخ الطلب</th>
                <th className="px-6 py-4 text-sm font-semibold text-gray-600">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filteredItems.map((item) => (
                <tr key={item.id} className="hover:bg-amber-50/30 transition-colors">
                  <td className="px-6 py-4">
                    <div className="font-bold text-gray-800">{item.requestedName}</div>
                  </td>
                  <td className="px-6 py-4 text-amber-600 font-bold">
                    {item.requestedQty}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-500">
                    {new Date(item.createdAt).toLocaleString('ar-EG')}
                  </td>
                  <td className="px-6 py-4">
                    <button
                      onClick={() => openModal(item)}
                      className="inline-flex items-center gap-2 px-4 py-2 bg-amber-100 text-amber-700 hover:bg-amber-200 rounded-lg font-semibold transition-colors text-sm"
                    >
                      <PlusCircle className="w-4 h-4" />
                      تعريف وإضافة للمخزن
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Definition Modal */}
      {isModalOpen && selectedItem && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl w-full max-w-2xl overflow-hidden shadow-2xl flex flex-col max-h-[90vh]">
            <div className="px-6 py-4 bg-amber-500 text-white flex justify-between items-center">
              <h2 className="text-xl font-bold flex items-center gap-2">
                <Package className="w-6 h-6" />
                تعريف صنف جديد
              </h2>
            </div>
            
            <div className="p-6 overflow-y-auto">
              <div className="mb-6 bg-amber-50 p-4 rounded-lg border border-amber-100">
                <p className="text-amber-800 font-medium">أنت تقوم بتعريف الصنف الذي طلبه مسؤول المبيعات:</p>
                <div className="flex gap-4 mt-2">
                  <span className="bg-white px-3 py-1 rounded shadow-sm text-amber-900 font-bold">الاسم: {selectedItem.requestedName}</span>
                  <span className="bg-white px-3 py-1 rounded shadow-sm text-amber-900 font-bold">الكمية: {selectedItem.requestedQty}</span>
                </div>
              </div>

              <form id="defineProductForm" onSubmit={handleSubmit} className="space-y-4">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">اسم الصنف (مطلوب)</label>
                    <input
                      required
                      type="text"
                      value={formData.name}
                      onChange={e => setFormData({...formData, name: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">التصنيف</label>
                    <select
                      value={formData.categoryId}
                      onChange={e => setFormData({...formData, categoryId: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    >
                      <option value="">-- اختر التصنيف --</option>
                      {categories.map(cat => (
                        <option key={cat.id} value={cat.id}>{cat.name}</option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">الباركود</label>
                    <input
                      type="text"
                      value={formData.barcode}
                      onChange={e => setFormData({...formData, barcode: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">المادة الفعالة</label>
                    <input
                      type="text"
                      value={formData.scientificName}
                      onChange={e => setFormData({...formData, scientificName: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">سعر الشراء</label>
                    <input
                      type="number"
                      min="0"
                      value={formData.cost}
                      onChange={e => setFormData({...formData, cost: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-bold text-gray-700 mb-1">سعر البيع</label>
                    <input
                      type="number"
                      min="0"
                      value={formData.sellingPrice}
                      onChange={e => setFormData({...formData, sellingPrice: e.target.value})}
                      className="w-full border-gray-300 rounded-lg shadow-sm focus:border-amber-500 focus:ring-amber-500"
                    />
                  </div>
                </div>
              </form>
            </div>
            
            <div className="px-6 py-4 bg-gray-50 border-t border-gray-100 flex justify-end gap-3">
              <button
                type="button"
                onClick={closeModal}
                className="px-6 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-100 font-semibold transition-colors"
                disabled={isSubmitting}
              >
                إلغاء
              </button>
              <button
                type="submit"
                form="defineProductForm"
                disabled={isSubmitting}
                className="px-6 py-2 bg-amber-500 text-white rounded-lg hover:bg-amber-600 font-bold shadow-sm transition-colors flex items-center gap-2"
              >
                {isSubmitting ? 'جاري الحفظ...' : 'حفظ الصنف وحل المشكلة'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
