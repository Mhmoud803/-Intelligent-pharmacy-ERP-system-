import apiClient from './client';
export interface InventoryDashboardStats {
  totalProducts: number;
  lowStockItems: number;
  outOfStockItems: number;
  totalValue: number;
  expiringBatches: number;
}

export const dashboardApi = {
  getStats: async (nearExpiryDays?: number): Promise<InventoryDashboardStats> => {
    const { data } = await apiClient.get<InventoryDashboardStats>(
      '/inventory/dashboard/stats',
      { params: nearExpiryDays != null ? { nearExpiryDays } : {} }
    );
    return data;
  },
};
