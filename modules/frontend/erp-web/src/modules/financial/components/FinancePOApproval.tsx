import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, Clock, Package, AlertCircle } from 'lucide-react';
import apiClient from '../../inventory/lib/api/client';

const FinancePOApproval = () => {
  const isAr = true;
  const queryClient = useQueryClient();
  const [approving, setApproving] = useState<number | null>(null);

  const { data: pos, isLoading, error } = useQuery({
    queryKey: ['pendingFinancePOs'],
    queryFn: async () => {
      const response = await apiClient.get('/finance/pos/pending-approval');
      return response.data;
    }
  });

  const approveMutation = useMutation({
    mutationFn: async (poId: number) => {
      await apiClient.post(`/finance/pos/${poId}/approve`);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pendingFinancePOs'] });
      setApproving(null);
    }
  });

  const handleApprove = (poId: number) => {
    setApproving(poId);
    approveMutation.mutate(poId);
  };

  if (isLoading) {
    return <div className="flex h-64 items-center justify-center"><div className="h-8 w-8 animate-spin rounded-full border-b-2 border-slate-900"></div></div>;
  }

  if (error) {
    return (
      <div className="flex h-64 flex-col items-center justify-center text-rose-500">
        <AlertCircle className="h-8 w-8 mb-2" />
        <p>{isAr ? 'خطأ في جلب بيانات أوامر الشراء' : 'Error fetching purchase orders'}</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h2 className="text-2xl font-bold text-slate-900">
          {isAr ? 'اعتماد أوامر الشراء مالياً' : 'Finance PO Approval'}
        </h2>
        <span className="rounded-full bg-blue-100 px-3 py-1 text-sm font-medium text-blue-800">
          {pos?.length || 0} {isAr ? 'قيد الانتظار' : 'Pending'}
        </span>
      </div>

      {pos?.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 py-12 text-center">
          <CheckCircle2 className="mx-auto h-12 w-12 text-emerald-400" />
          <h3 className="mt-4 text-lg font-medium text-slate-900">
            {isAr ? 'لا توجد أوامر شراء بانتظار الاعتماد المالي' : 'No POs pending finance approval'}
          </h3>
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {pos.map((po: any) => (
            <div key={po.poId} className="flex flex-col rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md">
              <div className="mb-4 flex items-start justify-between">
                <div>
                  <h3 className="font-bold text-slate-900">{po.poNumber || `PO-${po.poId}`}</h3>
                  <p className="text-sm text-slate-500">{po.supplierName}</p>
                </div>
                <div className="rounded-lg bg-orange-50 p-2 text-orange-600">
                  <Clock className="h-5 w-5" />
                </div>
              </div>
              
              <div className="mb-4 space-y-2">
                <div className="flex justify-between text-sm">
                  <span className="text-slate-500">{isAr ? 'المبلغ الإجمالي:' : 'Total Amount:'}</span>
                  <span className="font-medium text-slate-900">
                    EGP {po.grandTotal?.toLocaleString() || po.totalAmount?.toLocaleString() || '0'}
                  </span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-slate-500">{isAr ? 'تاريخ الطلب:' : 'Order Date:'}</span>
                  <span className="text-slate-900">{po.orderDate}</span>
                </div>
                <div className="flex items-center gap-1 text-sm text-slate-500">
                  <Package className="h-4 w-4" />
                  <span>{po.itemsCount || po.items?.length || 0} {isAr ? 'عناصر' : 'Items'}</span>
                </div>
              </div>

              <div className="mt-auto pt-4 border-t border-slate-100">
                <button
                  onClick={() => handleApprove(po.poId)}
                  disabled={approving === po.poId}
                  className="w-full rounded-xl bg-emerald-600 py-2.5 text-sm font-medium text-white transition-colors hover:bg-emerald-700 disabled:opacity-70 flex items-center justify-center gap-2"
                >
                  {approving === po.poId ? (
                    <div className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />
                  ) : (
                    <CheckCircle2 className="h-4 w-4" />
                  )}
                  {isAr ? 'موافقة ودفع' : 'Approve Payment'}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default FinancePOApproval;
