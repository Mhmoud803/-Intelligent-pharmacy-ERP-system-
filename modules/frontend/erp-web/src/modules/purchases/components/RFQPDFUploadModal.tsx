import { useState } from 'react';
import { Upload, X, FileText, Loader2, CheckCircle, AlertCircle, Edit2, Save, XCircle } from 'lucide-react';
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
      toast.error('Please select a PDF file');
      return;
    }

    try {
      setExtracting(true);
      const data = await rfqAPI.uploadPDF(rfqId, file);
      setExtractedData(data);
      setEditing(true);
      toast.success('PDF extracted successfully! Please review and confirm.');
    } catch (error: any) {
      toast.error(error?.error || 'Failed to extract data from PDF');
      console.error('Error uploading PDF:', error);
    } finally {
      setExtracting(false);
    }
  };

  const handleSave = async () => {
    if (!extractedData) return;

    try {
      setSaving(true);
      await rfqAPI.confirmExtraction(rfqId, extractedData);
      toast.success('Quotation saved successfully!');
      onSuccess();
      onClose();
      // Reset state
      setFile(null);
      setExtractedData(null);
      setEditing(false);
    } catch (error: any) {
      toast.error(error?.error || 'Failed to save quotation');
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
        <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between">
          <h2 className="text-2xl font-bold text-gray-900">Upload Supplier RFQ PDF</h2>
          <button
            onClick={onClose}
            className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100"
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

              <button
                onClick={handleUpload}
                disabled={!file || extracting}
                className="w-full px-6 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
              >
                {extracting ? (
                  <>
                    <Loader2 className="w-5 h-5 animate-spin" />
                    Extracting data...
                  </>
                ) : (
                  <>
                    <Upload className="w-5 h-5" />
                    Extract Data from PDF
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
                  <p className="font-medium text-green-900">Data extracted successfully!</p>
                  <p className="text-sm text-green-700">Please review and edit if needed, then approve or reject.</p>
                </div>
              </div>

              {/* Header Information */}
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Supplier Name</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.supplierName}
                      onChange={(e) => updateField('supplierName', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.supplierName}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">RFQ Number</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.rfqNumber || ''}
                      onChange={(e) => updateField('rfqNumber', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.rfqNumber || 'N/A'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Quotation Date</label>
                  {editing ? (
                    <input
                      type="date"
                      value={extractedData.quotationDate || ''}
                      onChange={(e) => updateField('quotationDate', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.quotationDate || 'N/A'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Currency</label>
                  {editing ? (
                    <input
                      type="text"
                      value={extractedData.currency || ''}
                      onChange={(e) => updateField('currency', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.currency || 'N/A'}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Delivery Lead Time (Days)</label>
                  {editing ? (
                    <input
                      type="number"
                      value={extractedData.deliveryLeadTimeDays || ''}
                      onChange={(e) => updateField('deliveryLeadTimeDays', parseInt(e.target.value) || 0)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg"
                    />
                  ) : (
                    <p className="text-gray-900">{extractedData.deliveryLeadTimeDays || 'N/A'}</p>
                  )}
                </div>
              </div>

              {/* Items Table */}
              <div>
                <h3 className="text-lg font-semibold text-gray-900 mb-4">Items</h3>
                <div className="overflow-x-auto">
                  <table className="min-w-full bg-white border border-gray-200 rounded-lg">
                    <thead>
                      <tr className="bg-gray-50">
                        <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">Product Name</th>
                        <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">Quantity</th>
                        <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">Unit Price</th>
                        <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">Total Price</th>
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
              <div className="bg-gray-50 rounded-lg p-4 space-y-2">
                <div className="flex justify-between">
                  <span className="font-medium text-gray-700">Subtotal:</span>
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        value={extractedData.subtotal || 0}
                        onChange={(e) => updateField('subtotal', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded"
                      />
                    ) : (
                      (extractedData.subtotal || 0).toFixed(2)
                    )}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="font-medium text-gray-700">Tax:</span>
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        value={extractedData.tax || 0}
                        onChange={(e) => updateField('tax', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded"
                      />
                    ) : (
                      (extractedData.tax || 0).toFixed(2)
                    )}
                  </span>
                </div>
                <div className="flex justify-between text-lg font-bold border-t border-gray-300 pt-2">
                  <span className="text-gray-900">Grand Total:</span>
                  <span className="text-gray-900">
                    {editing ? (
                      <input
                        type="number"
                        step="0.01"
                        value={extractedData.grandTotal}
                        onChange={(e) => updateField('grandTotal', parseFloat(e.target.value) || 0)}
                        className="w-32 px-2 py-1 border border-gray-300 rounded font-bold"
                      />
                    ) : (
                      extractedData.grandTotal.toFixed(2)
                    )}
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
                      Saving...
                    </>
                  ) : (
                    <>
                      <CheckCircle className="w-5 h-5" />
                      Approve & Save
                    </>
                  )}
                </button>
                <button
                  onClick={handleReject}
                  disabled={saving}
                  className="flex-1 px-6 py-3 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
                >
                  <XCircle className="w-5 h-5" />
                  Reject
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

