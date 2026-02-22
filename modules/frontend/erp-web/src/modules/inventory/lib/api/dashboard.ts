import apiClient from './client';
import type { InventoryDashboardStats } from './types';

export const dashboardApi = {
  getStats: async (nearExpiryDays?: number): Promise<InventoryDashboardStats> => {
    const { data } = await apiClient.get<InventoryDashboardStats>(
      '/inventory/dashboard/stats',
      { params: nearExpiryDays != null ? { nearExpiryDays } : {} }
    );
    return data;
  },
};
