import apiClient from './client';

export interface AnomalySummary {
  total_products: number;
  fast_moving: number;
  medium_moving: number;
  slow_moving: number;
  non_moving: number;
  seasonal: number;
  regular: number;
  insufficient_data: number;
  at_backorder_risk: number;
  backorder_risk_pct: number;
}

export interface AnomalyProductItem {
  product_code: string;
  item_name: string;
  movement_category: string;
  seasonality_label: string;
  backorder_risk_flag: number;
  backorder_risk_proba: number;
  stock_cover_weeks: number;
}

export interface AnomalyProductList {
  total: number;
  products: AnomalyProductItem[];
}

export interface AnomalyProductDetail {
  product_code: string;
  item_name: string;
  total_weeks: number;
  active_weeks: number;
  activity_rate: number;
  is_intermittent: boolean;
  avg_weekly_qty: number;
  max_weekly_qty: number;
  total_qty_sold: number;
  first_sale_week: string;
  last_sale_week: string;
  movement_category: string;
  seasonality_label: string;
  backorder_risk_flag: number;
  backorder_risk_proba: number;
}

export const anomalyApi = {
  getSummary: async (): Promise<AnomalySummary> => {
    const { data } = await apiClient.get<AnomalySummary>('/purchases/anomaly/summary');
    return data;
  },

  listProducts: async (): Promise<AnomalyProductItem[]> => {
    const { data } = await apiClient.get<AnomalyProductList>('/purchases/anomaly/products');
    return data?.products ?? [];
  },

  getProductDetails: async (productCode: string): Promise<AnomalyProductDetail> => {
    const { data } = await apiClient.get<AnomalyProductDetail>(`/purchases/anomaly/products/${productCode}`);
    return data;
  }
};
