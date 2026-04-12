import { useState, useRef } from 'react';
import { Upload, X, FileText, Loader2, CheckCircle, AlertCircle, Edit2, Save, XCircle, RefreshCw, Eye, EyeOff } from 'lucide-react';
import { rfqAPI, ExtractedRFQ, ExtractedRFQItem } from '../services/api';
import { toast } from 'sonner';

interface RFQPDFUploadModalProps {
  rfqId: number;
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export function RFQPDFUploadModal({ rfqId, isOpen, onClose, onSuccess }: RFQPDFUploadModalProps) {
  const [file, setFile] = useState<File | null>(null);
  const [extracting, setExtracting] = useState(false);
  const [extractedData, setExtractedData] = useState<ExtractedRFQ | null>(null);
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [extractionError, setExtractionError] = useState<string | null>(null);
  const [showDevInfo, setShowDevInfo] = useState(false);
  const extractionAttemptRef = useRef(0); // Track extraction attempts for idempotency

  if (!isOpen) return null;

  const handleFileSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selectedFile = e.target.files?.[0];
    if (selectedFile) {
      if (selectedFile.type !== 'application/pdf') {
        toast.error('Please select a PDF file');
        return;
      }
      if (selectedFile.size > 10 * 1024 * 1024) {
        toast.error('File size must be less than 10MB');
        return;
      }
      setFile(selectedFile);
      setExtractedData(null);
    }
  };

  const handleUpload = async () => {
    if (!file) {
      toast.error('يرجى اختيار ملف PDF');
      return;
    }

    // Prevent duplicate submissions
    const currentAttempt = ++extractionAttemptRef.current;

    try {
      setExtracting(true);
      setExtractionError(null);
      
      const data = await rfqAPI.uploadPDF(rfqId, file);
      
      // Check if this is still the current attempt
      if (currentAttempt !== extractionAttemptRef.current) {
        console.log('Ignoring stale extraction result');
        return;
      }
      
      setExtractedData(data);
      setEditing(true);
      
      // Show success with validation notes if any
      if (data.validationNotes) {
        toast.success('تم استخراج البيانات! يرجى مراجعة التنبيهات.', {
          description: data.validationNotes,
          duration: 8000,
        });
      } else {
        toast.success('تم استخراج البيانات بنجاح! يرجى المراجعة والتأكيد.');
      }
      
    } catch (error: any) {
      // Check if this is still the current attempt
      if (currentAttempt !== extractionAttemptRef.current) {
        return;
      }
      
      const errorMessage = error?.error || error?.message || 'فشل في استخراج البيانات من PDF';
      setExtractionError(errorMessage);
      toast.error(errorMessage);
      console.error('Error uploading PDF:', error);
    } finally {
      if (currentAttempt === extractionAttemptRef.current) {
      setExtracting(false);
      }
    }
  };
  
  const handleRetry = () => {
    setExtractionError(null);
    handleUpload();
  };

  const handleSave = async () => {
    if (!extractedData) return;
    
    // Basic validation
    if (!extractedData.supplierName?.trim()) {
      toast.error('اسم المورد مطلوب');
      return;
    }
    if (!extractedData.items || extractedData.items.length === 0) {
      toast.error('يجب إضافة صنف واحد على الأقل');
      return;
    }

    try {
      setSaving(true);
      await rfqAPI.confirmExtraction(rfqId, extractedData);
      toast.success('تم حفظ عرض السعر بنجاح!');
      onSuccess();
      onClose();
      // Reset state
      setFile(null);
      setExtractedData(null);
      setEditing(false);
      setExtractionError(null);
    } catch (error: any) {
      toast.error(error?.error || 'فشل في حفظ عرض السعر');
      console.error('Error saving quotation:', error);
    } finally {
      setSaving(false);
    }
  };

  const handleReject = () => {
    setExtractedData(null);
    setFile(null);
    setEditing(false);
    toast.info('Extraction rejected');
  };

  const updateItem = (index: number, field: keyof ExtractedRFQItem, value: string | number) => {
    if (!extractedData) return;
    const newItems = [...extractedData.items];
    newItems[index] = { ...newItems[index], [field]: value };
    setExtractedData({ ...extractedData, items: newItems });
  };

  const updateField = (field: keyof ExtractedRFQ, value: string | number) => {
    if (!extractedData) return;
    setExtractedData({ ...extractedData, [field]: value });
  };

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto">
        <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between" dir="rtl">
          <h2 className="text-2xl font-bold text-gray-900">رفع عرض سعر المورد (PDF)</h2>
          <button
            onClick={onClose}
            disabled={extracting || saving}
            className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 disabled:opacity-50"
          >
            <X className="w-6 h-6" />
          </button>
        </div>

        <div className="p-6 space-y-6">
          {!extractedData ? (
            // Upload Step
            <div className="space-y-4">
              <div className="border-2 border-dashed border-gray-300 rounded-xl p-8 text-center">
                <Upload className="w-12 h-12 text-gray-400 mx-auto mb-4" />
                <p className="text-gray-600 mb-4">Upload supplier quotation PDF</p>
                <input
                  type="file"
                  accept=".pdf"
                  onChange={handleFileSelect}
                  className="hidden"
                  id="pdf-upload"
                />
                <label
                  htmlFor="pdf-upload"
                  className="inline-flex items-center gap-2 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 cursor-pointer"
                >
                  <FileText className="w-5 h-5" />
                  Select PDF File
                </label>
                {file && (
                  <div className="mt-4">
                    <p className="text-sm text-gray-600">Selected: {file.name}</p>
                    <p className="text-xs text-gray-500">Size: {(file.size / 1024).toFixed(2)} KB</p>
                  </div>
                )}
              </div>

              {/* Error State */}
              {extractionError && (
                <div className="bg-red-50 border border-red-200 rounded-lg p-4">
                  <div className="flex items-start gap-3">
                    <AlertCircle className="w-6 h-6 text-red-600 flex-shrink-0" />
                    <div className="flex-1">
                      <p className="font-medium text-red-900 mb-1">فشل الاستخراج</p>
                      <p className="text-sm text-red-700 mb-3">{extractionError}</p>
                      <button
                        onClick={handleRetry}
                        disabled={extracting}
                        className="inline-flex items-center gap-2 px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 text-sm"
                      >
                        <RefreshCw className="w-4 h-4" />
                        إعادة المحاولة
                      </button>
                    </div>
                  </div>
                </div>
              )}

              <button
                onClick={handleUpload}
                disabled={!file || extracting}
                className="w-full px-6 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
              >
                {extracting ? (
                  <>
                    <Loader2 className="w-5 h-5 animate-spin" />
                    جاري الاستخراج... (قد يستغرق دقيقة)
                  </>
                ) : (
                  <>
                    <Upload className="w-5 h-5" />
                    استخراج البيانات من PDF
                  </>
                )}
              </button>
            </div>
          ) : (
            // Preview/Edit Step
            <div className="space-y-6">
              <div className="bg-green-50 border border-green-200 rounded-lg p-4 flex items-center gap-3">
                <CheckCircle className="w-6 h-6 text-green-600" />
                <div>
                  <p className="font-medium text-green-900">تم استخراج البيانات بنجاح!</p>
                  <p className="text-sm text-green-700">يرجى المراجعة والتعديل إذا لزم الأمر، ثم الموافقة أو الرفض.</p>
                  {extractedData.pdfFileName && (
                    <p className="text-xs text-green-600 mt-1">الملف: {extractedData.pdfFileName}</p>
                  )}
                </div>
              </div>
              
              {/* Validation Notes Warning */}
              {extractedData.validationNotes && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 flex items-start gap-3">
                  <AlertCircle className="w-6 h-6 text-yellow-600 flex-shrink-0" />
                  <div>
                    <p className="font-medium text-yellow-900 mb-1">تنبيهات المراجعة</p>
                    <p className="text-sm text-yellow-700">{extractedData.validationNotes}</p>
                  </div>
                </div>
              )}
              
              {/* Dev Info Toggle */}
              <button
                onClick={() => setShowDevInfo(!showDevInfo)}
                className="text-xs text-gray-500 hover:text-gray-700 flex items-center gap-1"
              >
                {showDevInfo ? <EyeOff className="w-3 h-3" /> : <Eye className="w-3 h-3" />}
                {showDevInfo ? 'إخفاء معلومات التطوير' : 'عرض معلومات التطوير'}
              </button>
              
              {showDevInfo && (
                <div className="bg-gray-100 rounded-lg p-3 text-xs font-mono text-gray-600 max-h-40 overflow-auto">
                  <p>Status: {extractedData.extractionStatus || 'N/A'}</p>
                  <p>Extracted At: {extractedData.extractedAt || 'N/A'}</p>
                  <p>File Size: {extractedData.pdfFileSize ? `${(extractedData.pdfFileSize / 1024).toFixed(2)} KB` : 'N/A'}</p>
                </div>
              )}

              {/* Header Information */}
              <div className="grid grid-cols-2 gap-4" dir="rtl">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">اسم المورد *</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.supplierName}
                      onChange={(e) => updateField('supplierName', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg text-right"
                      required
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.supplierName}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">رقم عرض السعر</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.rfqNumber || ''}
                      onChange={(e) => updateField('rfqNumber', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg text-right"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.rfqNumber || 'غير محدد'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">تاريخ العرض</label>
                  {editing ? (
                    <input
                      type="date"
                      value={extractedData.quotationDate || ''}
                      onChange={(e) => updateField('quotationDate', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.quotationDate || 'غير محدد'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">العملة</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.currency || ''}
                      onChange={(e) => updateField('currency', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg text-right"
                      placeholder="EGP, USD, EUR..."
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.currency || 'غير محدد'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">مدة التسليم (بالأيام)</label>
                  {editing ? (
                    <input
                      type="number"
                      min="0"
                      value={extractedData.deliveryLeadTimeDays || ''}
                      onChange={(e) => updateField('deliveryLeadTimeDays', parseInt(e.target.value) || 0)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.deliveryLeadTimeDays ? `${extractedData.deliveryLeadTimeDays} يوم` : 'غير محدد'}</p>
                  )}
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
                      {extractedData.items.map((item, index) => (
                        <tr key={index} className="border-t border-gray-200">
                          <td className="px-4 py-3">
                            {editing ? (
                              <input
                                type="text"
                                value={item.productName}
                                onChange={(e) => updateItem(index, 'productName', e.target.value)}
                                className="w-full px-2 py-1 border border-gray-300 rounded"
                              />
                            ) : (
                              <span className="text-gray-900">{item.productName}</span>
                            )}
                          </td>
                          <td className="px-4 py-3">
                            {editing ? (
                              <input
                                type="number"
                                value={item.quantity}
                                onChange={(e) => updateItem(index, 'quantity', parseInt(e.target.value) || 0)}
                                className="w-full px-2 py-1 border border-gray-300 rounded"
                              />
                            ) : (
                              <span className="text-gray-900">{item.quantity}</span>
                            )}
                          </td>
                          <td className="px-4 py-3">
                            {editing ? (
                              <input
                                type="number"
                                step="0.01"
                                value={item.unitPrice}
                                onChange={(e) => updateItem(index, 'unitPrice', parseFloat(e.target.value) || 0)}
                                className="w-full px-2 py-1 border border-gray-300 rounded"
                              />
                            ) : (
                              <span className="text-gray-900">{item.unitPrice.toFixed(2)}</span>
                            )}
                          </td>
                          <td className="px-4 py-3">
                            {editing ? (
                              <input
                                type="number"
                                step="0.01"
                                value={item.totalPrice}
                                onChange={(e) => updateItem(index, 'totalPrice', parseFloat(e.target.value) || 0)}
                                className="w-full px-2 py-1 border border-gray-300 rounded"
                              />
                            ) : (
                              <span className="text-gray-900">{item.totalPrice.toFixed(2)}</span>
                            )}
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
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        value={extractedData.subtotal || 0}
                        onChange={(e) => updateField('subtotal', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded text-left"
                        dir="ltr"
                      />
                    ) : (
                      (extractedData.subtotal || 0).toFixed(2)
                    )}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="font-medium text-gray-700">الضريبة:</span>
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        value={extractedData.tax || 0}
                        onChange={(e) => updateField('tax', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded text-left"
                        dir="ltr"
                      />
                    ) : (
                      (extractedData.tax || 0).toFixed(2)
                    )}
                  </span>
                </div>
                <div className="flex justify-between text-lg font-bold border-t border-gray-300 pt-2">
                  <span className="text-gray-900">الإجمالي الكلي:</span>
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        value={extractedData.grandTotal}
                        onChange={(e) => updateField('grandTotal', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded font-bold text-left"
                        dir="ltr"
                        required
                      />
                    ) : (
                      extractedData.grandTotal.toFixed(2)
                    )}
                    <span className="text-sm font-normal mr-1">{extractedData.currency || ''}</span>
                  </span>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex gap-4">
                <button
                  onClick={handleSave}
                  disabled={saving}
                  className="flex-1 px-6 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
                >
                  {saving ? (
                    <>
                      <Loader2 className="w-5 h-5 animate-spin" />
                      جاري الحفظ...
                    </>
                  ) : (
                    <>
                      <CheckCircle className="w-5 h-5" />
                      موافقة وحفظ
                    </>
                  )}
                </button>
                <button
                  onClick={handleReject}
                  disabled={saving}
                  className="flex-1 px-6 py-3 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
                >
                  <XCircle className="w-5 h-5" />
                  رفض
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

