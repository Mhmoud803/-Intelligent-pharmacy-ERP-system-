import { useState, useEffect } from 'react';
import { Package, CheckCircle, XCircle, Clock, FileText, Eye, AlertCircle, Loader2, ArrowRight } from 'lucide-react';
import { toast } from 'sonner';
import { warehouseRequestAPI, WarehouseRequest } from '../services/api';

export function WarehouseRequests() {
  const [requests, setRequests] = useState<WarehouseRequest[]>([]);
  const [selectedRequest, setSelectedRequest] = useState<WarehouseRequest | null>(null);
  const [showApprovalModal, setShowApprovalModal] = useState(false);
  const [showRejectionModal, setShowRejectionModal] = useState(false);
  const [rejectionReason, setRejectionReason] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchWarehouseRequests();
  }, []);

  const fetchWarehouseRequests = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await warehouseRequestAPI.getAll();
      console.log("Fetched warehouse requests:", data);
      setRequests(Array.isArray(data) ? data : []);
    } catch (err: any) {
      console.error("Error fetching warehouse requests:", err);
      const errorMessage = err?.error || err?.message || "Failed to fetch warehouse requests";
      setError(errorMessage);
      toast.error(errorMessage);
      setRequests([]); // Set empty array on error
    } finally {
      setLoading(false);
    }
  };

  const handleApprove = async () => {
    if (selectedRequest) {
      try {
        await warehouseRequestAPI.approve(selectedRequest.id);
        toast.success("Request approved successfully");
        setShowApprovalModal(false);
        setSelectedRequest(null);
        fetchWarehouseRequests();
      } catch (err: any) {
        toast.error(err?.error || "Failed to approve request");
      }
    }
  };

  const handleReject = async () => {
    if (selectedRequest && rejectionReason.trim()) {
      try {
        await warehouseRequestAPI.reject(selectedRequest.id, { reason: rejectionReason });
        toast.success("Request rejected");
        setShowRejectionModal(false);
        setSelectedRequest(null);
        setRejectionReason('');
        fetchWarehouseRequests();
      } catch (err: any) {
        toast.error(err?.error || "Failed to reject request");
      }
    }
  };

  const handleConvertToRFQ = async (requestId: number) => {
    try {
      const updatedRequest = await warehouseRequestAPI.convertToRFQ(requestId);
      toast.success(`تم تحويل الطلب إلى RFQ بنجاح! RFQ ID: ${updatedRequest.rfqId}`);
      fetchWarehouseRequests();
    } catch (err: any) {
      toast.error(err?.error || "فشل في تحويل الطلب إلى RFQ");
      console.error("Error converting to RFQ:", err);
    }
  };

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-700 border border-yellow-300';
      case 'approved': return 'bg-green-100 text-green-700 border border-green-300';
      case 'rejected': return 'bg-red-100 text-red-700 border border-red-300';
      case 'processing': return 'bg-blue-100 text-blue-700 border border-blue-300';
      default: return 'bg-gray-100 text-gray-700 border border-gray-300';
    }
  };

  const getPriorityColor = (priority: string) => {
    switch (priority) {
      case 'عالي': return 'bg-red-100 text-red-700 border border-red-300';
      case 'متوسط': return 'bg-blue-100 text-blue-700 border border-blue-300';
      case 'منخفض': return 'bg-gray-100 text-gray-700 border border-gray-300';
      default: return 'bg-gray-100 text-gray-700 border border-gray-300';
    }
  };

  const getStatusText = (status: string) => {
    switch (status) {
      case 'pending': return 'في الانتظار';
      case 'approved': return 'موافق عليه';
      case 'rejected': return 'مرفوض';
      case 'processing': return 'قيد المعالجة';
      default: return status;
    }
  };

  const pendingCount = requests.filter(r => r.status === 'pending').length;
  const approvedCount = requests.filter(r => r.status === 'approved').length;
  const rejectedCount = requests.filter(r => r.status === 'rejected').length;

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-gray-900 mb-2">طلبات المخزن</h1>
            <p className="text-gray-600">إدارة الطلبات الواردة من الفروع وتحويلها إلى RFQ</p>
          </div>
        </div>
        <div className="flex flex-col items-center justify-center gap-4 p-12 bg-white rounded-xl">
          <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          <p className="text-gray-600">Loading warehouse requests...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">طلبات المخزن</h1>
          <p className="text-gray-600">إدارة الطلبات الواردة من الفروع وتحويلها إلى RFQ</p>
        </div>
      </div>


      {/* Stats Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-gradient-to-br from-yellow-50 to-yellow-100 rounded-2xl p-6 shadow-lg">
          <div className="flex items-center justify-between mb-4">
            <div className="p-3 bg-gradient-to-br from-yellow-500 to-yellow-600 rounded-xl shadow-lg">
              <Clock className="w-6 h-6 text-white" />
            </div>
          </div>
          <div className="text-3xl font-bold text-gray-900 mb-1">{pendingCount}</div>
          <div className="text-sm text-gray-600">طلبات في الانتظار</div>
        </div>

        <div className="bg-gradient-to-br from-green-50 to-green-100 rounded-2xl p-6 shadow-lg">
          <div className="flex items-center justify-between mb-4">
            <div className="p-3 bg-gradient-to-br from-green-500 to-green-600 rounded-xl shadow-lg">
              <CheckCircle className="w-6 h-6 text-white" />
            </div>
          </div>
          <div className="text-3xl font-bold text-gray-900 mb-1">{approvedCount}</div>
          <div className="text-sm text-gray-600">طلبات موافق عليها</div>
        </div>

        <div className="bg-gradient-to-br from-red-50 to-red-100 rounded-2xl p-6 shadow-lg">
          <div className="flex items-center justify-between mb-4">
            <div className="p-3 bg-gradient-to-br from-red-500 to-red-600 rounded-xl shadow-lg">
              <XCircle className="w-6 h-6 text-white" />
            </div>
          </div>
          <div className="text-3xl font-bold text-gray-900 mb-1">{rejectedCount}</div>
          <div className="text-sm text-gray-600">طلبات مرفوضة</div>
        </div>
      </div>

      {/* Requests Table */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h2 className="text-gray-900">جميع طلبات المخزن</h2>
        </div>
        {requests.length === 0 ? (
          <div className="p-12 text-center">
            <Package className="w-12 h-12 text-gray-400 mx-auto mb-4" />
            <p className="text-gray-500">No warehouse requests found</p>
            <p className="text-gray-400 text-sm mt-2">
              {error ? error : 'No requests available'}
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-gray-50 border-b border-gray-200">
                <tr>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">رقم الطلب</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">الفرع</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">مقدم الطلب</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">التاريخ</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">عدد الأصناف</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">القيمة المتوقعة</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">الأولوية</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">الحالة</th>
                  <th className="px-6 py-4 text-right text-gray-700 font-medium">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {requests.map((request) => (
                  <tr key={request.id} className="hover:bg-gray-50 transition-colors">
                    <td className="px-6 py-4">
                      <div className="font-medium text-blue-600">{request.id}</div>
                    </td>
                    <td className="px-6 py-4">
                      <div className="font-medium text-gray-900">{request.branch}</div>
                      <div className="text-sm text-gray-500">{request.location}</div>
                    </td>
                    <td className="px-6 py-4 text-gray-600">{request.requestedBy}</td>
                    <td className="px-6 py-4 text-gray-600">{request.requestDate}</td>
                    <td className="px-6 py-4 text-gray-900 font-medium">{request.totalItems}</td>
                    <td className="px-6 py-4 text-gray-900 font-medium">{request.totalValue}</td>
                    <td className="px-6 py-4">
                      <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getPriorityColor(request.priority)}`}>
                        {request.priority}
                      </span>
                    </td>
                    <td className="px-6 py-4">
                      <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getStatusColor(request.status)}`}>
                        {getStatusText(request.status)}
                      </span>
                    </td>
                    <td className="px-6 py-4">
                      <div className="flex gap-2">
                        <button
                          onClick={() => setSelectedRequest(request)}
                          className="text-blue-600 hover:text-blue-700 text-sm font-medium transition-colors"
                          title="عرض التفاصيل"
                        >
                          <Eye className="w-4 h-4" />
                        </button>
                        {request.status === 'pending' && (
                          <>
                            <button
                              onClick={() => {
                                setSelectedRequest(request);
                                setShowApprovalModal(true);
                              }}
                              className="text-green-600 hover:text-green-700 text-sm font-medium transition-colors"
                              title="الموافقة"
                            >
                              <CheckCircle className="w-4 h-4" />
                            </button>
                            <button
                              onClick={() => {
                                setSelectedRequest(request);
                                setShowRejectionModal(true);
                              }}
                              className="text-red-600 hover:text-red-700 text-sm font-medium transition-colors"
                              title="الرفض"
                            >
                              <XCircle className="w-4 h-4" />
                            </button>
                            <button
                              onClick={() => handleConvertToRFQ(request.id)}
                              className="text-purple-600 hover:text-purple-700 text-sm font-medium transition-colors flex items-center gap-1 px-2 py-1 rounded bg-purple-50 hover:bg-purple-100"
                              title="تحويل إلى RFQ"
                            >
                              <ArrowRight className="w-4 h-4" />
                              <span className="text-xs">RFQ</span>
                            </button>
                          </>
                        )}
                        {request.status === 'approved' && !request.rfqId && (
                          <button
                            onClick={() => handleConvertToRFQ(request.id)}
                            className="text-purple-600 hover:text-purple-700 text-sm font-medium transition-colors flex items-center gap-1 px-2 py-1 rounded bg-purple-50 hover:bg-purple-100"
                            title="تحويل إلى RFQ"
                          >
                            <ArrowRight className="w-4 h-4" />
                            <span className="text-xs">RFQ</span>
                          </button>
                        )}
                        {request.rfqId && (
                          <span className="text-xs text-purple-600 bg-purple-50 px-2 py-1 rounded" title={`RFQ ID: ${request.rfqId}`}>
                            RFQ: {request.rfqId}
                          </span>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Detail Modal - Keep existing modal code */}
      {selectedRequest && !showApprovalModal && !showRejectionModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between">
              <div>
                <h2 className="text-gray-900 mb-1">تفاصيل طلب المخزن</h2>
                <p className="text-gray-600">{selectedRequest.id}</p>
              </div>
              <button
                onClick={() => setSelectedRequest(null)}
                className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 transition-colors"
              >
                ×
              </button>
            </div>

            <div className="p-6 space-y-6">
              <div className="grid grid-cols-2 gap-6">
                <div>
                  <label className="text-sm font-medium text-gray-500">رقم الطلب</label>
                  <p className="text-lg font-semibold text-gray-900 mt-1">{selectedRequest.id}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">الحالة</label>
                  <p className="mt-1">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getStatusColor(selectedRequest.status)}`}>
                      {getStatusText(selectedRequest.status)}
                    </span>
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">الفرع</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.branch}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">الموقع</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.location}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">مقدم الطلب</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.requestedBy}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">تاريخ الطلب</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.requestDate}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">عدد الأصناف</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.totalItems}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">القيمة المتوقعة</label>
                  <p className="text-lg text-gray-900 mt-1">{selectedRequest.totalValue}</p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">الأولوية</label>
                  <p className="mt-1">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getPriorityColor(selectedRequest.priority)}`}>
                      {selectedRequest.priority}
                    </span>
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Approval Modal */}
      {showApprovalModal && selectedRequest && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6">
            <div className="text-center mb-6">
              <div className="w-16 h-16 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4">
                <CheckCircle className="w-8 h-8 text-green-600" />
              </div>
              <h2 className="text-gray-900 mb-2">الموافقة على الطلب</h2>
              <p className="text-gray-600">هل أنت متأكد من الموافقة على طلب المخزن {selectedRequest.id}؟</p>
            </div>

            <div className="flex gap-3">
              <button
                onClick={handleApprove}
                className="flex-1 px-6 py-3 bg-green-600 text-white rounded-xl hover:bg-green-700 transition-colors"
              >
                تأكيد الموافقة
              </button>
              <button
                onClick={() => {
                  setShowApprovalModal(false);
                  setSelectedRequest(null);
                }}
                className="flex-1 px-6 py-3 bg-gray-200 text-gray-700 rounded-xl hover:bg-gray-300 transition-colors"
              >
                إلغاء
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Rejection Modal */}
      {showRejectionModal && selectedRequest && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6">
            <div className="text-center mb-6">
              <div className="w-16 h-16 bg-red-100 rounded-full flex items-center justify-center mx-auto mb-4">
                <XCircle className="w-8 h-8 text-red-600" />
              </div>
              <h2 className="text-gray-900 mb-2">رفض الطلب</h2>
              <p className="text-gray-600">برجاء إدخال سبب رفض طلب المخزن {selectedRequest.id}</p>
            </div>

            <div className="mb-6">
              <label className="block text-sm font-medium text-gray-700 mb-2">سبب الرفض</label>
              <textarea
                value={rejectionReason}
                onChange={(e) => setRejectionReason(e.target.value)}
                placeholder="اكتب سبب رفض الطلب..."
                className="w-full px-4 py-3 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-red-500 resize-none"
                rows={4}
              />
            </div>

            <div className="flex gap-3">
              <button
                onClick={handleReject}
                disabled={!rejectionReason.trim()}
                className={`flex-1 px-6 py-3 bg-red-600 text-white rounded-xl hover:bg-red-700 transition-colors ${
                  !rejectionReason.trim() ? 'opacity-50 cursor-not-allowed' : ''
                }`}
              >
                تأكيد الرفض
              </button>
              <button
                onClick={() => {
                  setShowRejectionModal(false);
                  setSelectedRequest(null);
                  setRejectionReason('');
                }}
                className="flex-1 px-6 py-3 bg-gray-200 text-gray-700 rounded-xl hover:bg-gray-300 transition-colors"
              >
                إلغاء
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
