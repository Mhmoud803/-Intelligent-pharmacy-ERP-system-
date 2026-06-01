import { useState, useEffect } from 'react';
import { X, Loader2, CheckCircle, Save } from 'lucide-react';
import { rfqAPI, ExtractedRFQ, ExtractedRFQItem } from '../services/api';
import { toast } from 'sonner';
import Select from 'react-select';

interface RFQManualEntryModalProps {
  rfqId: number;
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
  supplierOptions: { value: number; label: string }[];
  initialItems: { productName?: string; qty?: number }[];
}

export function RFQManualEntryModal({ rfqId, isOpen, onClose, onSuccess, supplierOptions, initialItems }: RFQManualEntryModalProps) {
  const [saving, setSaving] = useState(false);
  
  // Initialize the form state
  const [formData, setFormData] = useState<ExtractedRFQ>({
    supplierName: '',
    rfqNumber: `RFQ-${rfqId}`,
    quotationDate: new Date().toISOString().split('T')[0],
    currency: 'ج.م',
    deliveryLeadTimeDays: 0,
    items: initialItems.map(item => ({
      productName: item.productName || 'Unknown Product',
      quantity: item.qty || 1,
      unitPrice: 0,
      totalPrice: 0
    })),
    subtotal: 0,
    tax: 0,
    grandTotal: 0,
    extractionStatus: 'SUCCESS',
    validationNotes: 'تم الإدخال يدوياً'
  });

  const [selectedSupplierId, setSelectedSupplierId] = useState<number | null>(null);

  // Recalculate totals whenever items or tax changes
  useEffect(() => {
    let newSubtotal = 0;
    const updatedItems = formData.items.map(item => {
      const total = item.quantity * item.unitPrice;
      newSubtotal += total;
      return { ...item, totalPrice: total };
    });

    const newGrandTotal = newSubtotal + formData.tax;

    setFormData(prev => ({
      ...prev,
      items: updatedItems,
      subtotal: newSubtotal,
      grandTotal: newGrandTotal
    }));
  }, [formData.items.map(i => i.unitPrice).join(','), formData.items.map(i => i.quantity).join(','), formData.tax]);

  if (!isOpen) return null;

  const updateItem = (index: number, field: keyof ExtractedRFQItem, value: string | number) => {
    const newItems = [...formData.items];
    newItems[index] = { ...newItems[index], [field]: value };
    setFormData({ ...formData, items: newItems });
  };

  const updateField = (field: keyof ExtractedRFQ, value: string | number) => {
    setFormData({ ...formData, [field]: value });
  };

  const handleSupplierChange = (selectedOption: any) => {
    setSelectedSupplierId(selectedOption ? selectedOption.value : null);
    updateField('supplierName', selectedOption ? selectedOption.label : '');
  };

  const handleSave = async () => {
    // Basic validation
    if (!formData.supplierName?.trim()) {
      toast.error('اسم المورد مطلوب');
      return;
    }
    if (!formData.items || formData.items.length === 0) {
      toast.error('يجب إضافة صنف واحد على الأقل');
      return;
    }

    try {
      setSaving(true);
      await rfqAPI.confirmExtraction(rfqId, formData);
      toast.success('تم حفظ عرض السعر يدوياً بنجاح!');
      onSuccess();
      onClose();
    } catch (error: any) {
      toast.error(error?.error || 'فشل في حفظ عرض السعر');
      console.error('Error saving quotation:', error);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto">
        <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between" dir="rtl">
          <h2 className="text-2xl font-bold text-gray-900">إدخال عرض السعر يدوياً</h2>
          <button
            onClick={onClose}
            disabled={saving}
            className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 disabled:opacity-50"
          >
            <X className="w-6 h-6" />
          </button>
        </div>

        <div className="p-6 space-y-6">
          {/* Header Information */}
          <div className="grid grid-cols-2 gap-4" dir="rtl">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">اسم المورد *</label>
              <Select
                options={supplierOptions}
                value={supplierOptions.find(o => o.value === selectedSupplierId) || null}
                onChange={handleSupplierChange}
                placeholder="ابحث عن مورد..."
                className="react-select-container"
                classNamePrefix="react-select"
                isClearable
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">رقم عرض السعر</label>
              <input
                type="text"
                value={formData.rfqNumber || ''}
                onChange={(e) => updateField('rfqNumber', e.target.value)}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-right bg-gray-100 cursor-not-allowed"
                disabled
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ العرض</label>
              <input
                type="date"
                value={formData.quotationDate || ''}
                onChange={(e) => updateField('quotationDate', e.target.value)}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg bg-gray-100 cursor-not-allowed"
                disabled
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">العملة</label>
              <input
                type="text"
                value={formData.currency || ''}
                onChange={(e) => updateField('currency', e.target.value)}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-right"
                placeholder="EGP, USD, EUR..."
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">مدة التسليم (بالأيام)</label>
              <input
                type="number"
                min="0"
                value={formData.deliveryLeadTimeDays || ''}
                onChange={(e) => updateField('deliveryLeadTimeDays', parseInt(e.target.value) || 0)}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg"
              />
            </div>
          </div>

          {/* Items Table */}
          <div>
            <h3 className="text-lg font-semibold text-gray-900 mb-4 text-right">الأصناف</h3>
            <div className="overflow-x-auto">
              <table className="min-w-full bg-white border border-gray-200 rounded-lg" dir="rtl">
                <thead>
                  <tr className="bg-gray-50">
                    <th className="px-4 py-3 text-right text-xs font-medium text-gray-500">اسم المنتج</th>
                    <th className="px-4 py-3 text-right text-xs font-medium text-gray-500">الكمية</th>
                    <th className="px-4 py-3 text-right text-xs font-medium text-gray-500">سعر الوحدة</th>
                    <th className="px-4 py-3 text-right text-xs font-medium text-gray-500">الإجمالي</th>
                  </tr>
                </thead>
                <tbody>
                  {formData.items.map((item, index) => (
                    <tr key={index} className="border-t border-gray-200">
                      <td className="px-4 py-3">
                        <input
                          type="text"
                          value={item.productName}
                          onChange={(e) => updateItem(index, 'productName', e.target.value)}
                          className="w-full px-2 py-1 border border-gray-300 rounded bg-gray-100 cursor-not-allowed"
                          disabled
                        />
                      </td>
                      <td className="px-4 py-3">
                        <input
                          type="number"
                          value={item.quantity}
                          onChange={(e) => updateItem(index, 'quantity', parseInt(e.target.value) || 0)}
                          className="w-full px-2 py-1 border border-gray-300 rounded bg-gray-100 cursor-not-allowed"
                          disabled
                        />
                      </td>
                      <td className="px-4 py-3">
                        <input
                          type="number"
                          step="0.01"
                          value={item.unitPrice}
                          onChange={(e) => updateItem(index, 'unitPrice', parseFloat(e.target.value) || 0)}
                          className="w-full px-2 py-1 border border-gray-300 rounded"
                        />
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-gray-900">{item.totalPrice.toFixed(2)}</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Totals */}
          <div className="bg-gray-50 rounded-lg p-4 space-y-2" dir="rtl">
            <div className="flex justify-between">
              <span className="font-medium text-gray-700">المجموع الفرعي:</span>
              <span className="text-gray-900">{(formData.subtotal || 0).toFixed(2)}</span>
            </div>
            <div className="flex justify-between">
              <span className="font-medium text-gray-700">الضريبة:</span>
              <span className="text-gray-900">
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  value={formData.tax || ''}
                  onChange={(e) => updateField('tax', parseFloat(e.target.value) || 0)}
                  className="w-32 px-2 py-1 border border-gray-300 rounded text-left"
                  dir="ltr"
                />
              </span>
            </div>
            <div className="flex justify-between text-lg font-bold border-t border-gray-300 pt-2">
              <span className="text-gray-900">الإجمالي الكلي:</span>
              <span className="text-gray-900">
                {(formData.grandTotal || 0).toFixed(2)}
                <span className="text-sm font-normal mr-1">{formData.currency || ''}</span>
              </span>
            </div>
          </div>

          {/* Action Buttons */}
          <div className="flex gap-4">
            <button
              onClick={handleSave}
              disabled={saving}
              className="flex-1 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
            >
              {saving ? (
                <>
                  <Loader2 className="w-5 h-5 animate-spin" />
                  جاري الحفظ...
                </>
              ) : (
                <>
                  <Save className="w-5 h-5" />
                  حفظ العرض
                </>
              )}
            </button>
            <button
              onClick={onClose}
              disabled={saving}
              className="flex-1 px-6 py-3 bg-gray-200 text-gray-800 rounded-lg hover:bg-gray-300 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
            >
              إلغاء
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
