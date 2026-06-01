import React, { useState } from 'react';
import { useCreateProduct } from '../../inventory/lib/query/products';
import { Button } from '../../inventory/components/ui/button';
import { useCategories } from '../../inventory/lib/query/categories';

export interface ProductFormData {
  name: string;
  barcode: string;
  sku: string;
  scientificName: string;
  description: string;
  cost: number;
  sellingPrice: number;
  isDrug: boolean;
  controlledSubstance: boolean;
  primaryCategoryId?: number;
}

interface CreateProductDialogProps {
  initialName?: string;
  title?: string;
  submitLabel?: string;
  onClose: () => void;
  onSuccess: (productId: string) => void;
  /** When set, skips default inventory create and calls this instead (e.g. evaluate flow). */
  onSubmitCustom?: (data: ProductFormData) => Promise<string>;
}

export function CreateProductDialog({
  initialName = '',
  title = 'إضافة منتج جديد',
  submitLabel = 'حفظ المنتج',
  onClose,
  onSuccess,
  onSubmitCustom,
}: CreateProductDialogProps) {
  const [formData, setFormData] = useState({
    name: initialName,
    barcode: '',
    sku: '',
    scientificName: '',
    description: '',
    cost: 0,
    sellingPrice: 0,
    isDrug: false,
    controlledSubstance: false,
    primaryCategoryId: undefined as number | undefined,
  });

  const createMutation = useCreateProduct();
  const { data: categories = [] } = useCategories();

  const handleSave = async () => {
    if (!formData.name) {
      alert('الرجاء إدخال اسم المنتج');
      return;
    }

    try {
      if (onSubmitCustom) {
        const productId = await onSubmitCustom(formData);
        onSuccess(productId);
        return;
      }
      const response = await createMutation.mutateAsync(formData as any);
      const productId = (response as any).id;
      if (productId) {
        onSuccess(productId);
      } else {
        alert('حدث خطأ: لم يتم إرجاع معرف المنتج.');
      }
    } catch (e) {
      console.error(e);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" dir="rtl">
      <div className="bg-white rounded-2xl shadow-xl max-w-2xl w-full max-h-[90vh] flex flex-col">
        <div className="p-6 border-b border-gray-100 flex justify-between items-center bg-gray-50/50">
          <h2 className="text-xl font-bold text-gray-900">{title}</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600">
            &times;
          </button>
        </div>

        <div className="p-6 overflow-y-auto">
          <div className="grid grid-cols-2 gap-6">
            <div className="col-span-2">
              <label className="block text-sm text-gray-700 mb-2">اسم المنتج *</label>
              <input
                type="text"
                value={formData.name}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                placeholder="أدخل اسم المنتج"
              />
            </div>
            
            <div>
              <label className="block text-sm text-gray-700 mb-2">الباركود (Barcode)</label>
              <input
                type="text"
                value={formData.barcode}
                onChange={(e) => setFormData({ ...formData, barcode: e.target.value })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div>
              <label className="block text-sm text-gray-700 mb-2">رمز المنتج (SKU)</label>
              <input
                type="text"
                value={formData.sku}
                onChange={(e) => setFormData({ ...formData, sku: e.target.value })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div>
              <label className="block text-sm text-gray-700 mb-2">الاسم العلمي</label>
              <input
                type="text"
                value={formData.scientificName}
                onChange={(e) => setFormData({ ...formData, scientificName: e.target.value })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div>
              <label className="block text-sm text-gray-700 mb-2">التكلفة</label>
              <input
                type="number"
                min="0"
                value={formData.cost}
                onChange={(e) => setFormData({ ...formData, cost: Number(e.target.value) })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div>
              <label className="block text-sm text-gray-700 mb-2">سعر البيع</label>
              <input
                type="number"
                min="0"
                value={formData.sellingPrice}
                onChange={(e) => setFormData({ ...formData, sellingPrice: Number(e.target.value) })}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div>
              <label className="block text-sm text-gray-700 mb-2">التصنيف (Category)</label>
              <select
                value={formData.primaryCategoryId ?? ''}
                onChange={(e) =>
                  setFormData({
                    ...formData,
                    primaryCategoryId: e.target.value ? Number(e.target.value) : undefined,
                  })
                }
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white"
              >
                <option value="">اختياري (بدون تصنيف)</option>
                {categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="col-span-2">
              <label className="block text-sm text-gray-700 mb-2">الوصف</label>
              <textarea
                value={formData.description}
                onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                rows={3}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>

            <div className="flex items-center gap-2">
              <input
                type="checkbox"
                id="isDrug"
                checked={formData.isDrug}
                onChange={(e) => setFormData({ ...formData, isDrug: e.target.checked })}
                className="w-4 h-4 text-blue-600 rounded"
              />
              <label htmlFor="isDrug" className="text-sm text-gray-700">دواء (Drug)</label>
            </div>

            <div className="flex items-center gap-2">
              <input
                type="checkbox"
                id="controlledSubstance"
                checked={formData.controlledSubstance}
                onChange={(e) => setFormData({ ...formData, controlledSubstance: e.target.checked })}
                className="w-4 h-4 text-blue-600 rounded"
              />
              <label htmlFor="controlledSubstance" className="text-sm text-gray-700">مادة خاضعة للرقابة</label>
            </div>
          </div>
        </div>

        <div className="p-6 border-t border-gray-100 flex justify-end gap-3 bg-gray-50/50">
          <Button variant="outline" onClick={onClose}>إلغاء</Button>
          <Button onClick={handleSave} disabled={createMutation.isPending}>
            {createMutation.isPending ? 'جاري الحفظ...' : submitLabel}
          </Button>
        </div>
      </div>
    </div>
  );
}
