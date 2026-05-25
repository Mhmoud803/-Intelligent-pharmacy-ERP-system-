import apiClient from './client';

export interface StockTransfer {
  id: number;
  productId: number;
  productName?: string;
  sourceWarehouseId: number;
  destinationInventoryId: number;
  transferredQty: number;
  status: 'IN_TRANSIT' | 'RECEIVED' | 'DENIED';
  transferDate: string;
}

export const transfersApi = {
  fetchIncomingTransfers: async (locationId: number): Promise<StockTransfer[]> => {
    const { data } = await apiClient.get<StockTransfer[]>(`/inventory/transfers/incoming?locationId=${locationId}`);
    return data;
  },

  acceptTransfer: async (id: number): Promise<void> => {
    await apiClient.post(`/inventory/transfers/${id}/accept`);
  },

  denyTransfer: async (id: number): Promise<void> => {
    await apiClient.post(`/inventory/transfers/${id}/deny`);
  },
};
