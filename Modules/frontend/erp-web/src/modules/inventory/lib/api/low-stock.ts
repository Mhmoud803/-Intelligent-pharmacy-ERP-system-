import apiClient from './client';
import type {
  LowStockProduct,
  LowStockFilters,
  CreateReplenishmentRequest,
  ReplenishmentRequest,
} from './types';

export const lowStockApi = {
  /**
   * Get all products with stock below their threshold
   */
  getLowStockProducts: async (filters?: LowStockFilters): Promise<LowStockProduct[]> => {
    const { data } = await apiClient.get<LowStockProduct[]>('/inventory/low-stock', {
      params: filters,
    });
    return data;
  },

  /**
   * Create a replenishment request for a low-stock product
   */
  createReplenishmentRequest: async (request: CreateReplenishmentRequest): Promise<ReplenishmentRequest> => {
    const { data } = await apiClient.post<ReplenishmentRequest>('/inventory/replenishment-requests', request);
    return data;
  },

  /**
   * Check if a product has an open replenishment request
   */
  checkOpenRequest: async (productId: number, locationId?: number): Promise<{ hasOpenRequest: boolean }> => {
    const { data } = await apiClient.get<{ hasOpenRequest: boolean }>('/inventory/replenishment-requests/check', {
      params: { productId, locationId },
    });
    return data;
  },
};

