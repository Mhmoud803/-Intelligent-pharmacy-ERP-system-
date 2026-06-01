import apiClient from './client';

export interface StockTransfer {
  id: string;
  productId: string;
  productName?: string;
  sourceWarehouseId: string;
  destinationInventoryId: string;
  transferredQty: number;
  status: 'IN_TRANSIT' | 'RECEIVED' | 'DENIED';
  transferDate: string;
}

export const transfersApi = {
  fetchIncomingTransfers: async (locationId: string): Promise<StockTransfer[]> => {
    const { data } = await apiClient.get<StockTransfer[]>(`/inventory/transfers/incoming?locationId=${locationId}`);
    return data;
  },

  acceptTransfer: async (id: string): Promise<void> => {
    await apiClient.post(`/inventory/transfers/${id}/accept`);
  },

  denyTransfer: async (id: string): Promise<void> => {
    await apiClient.post(`/inventory/transfers/${id}/deny`);
  },
};
