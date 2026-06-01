import apiClient from './client';

export interface MissingProductLog {
  id: number;
  requestedName: string;
  requestedQty: number;
  status: string;
  createdAt: string;
}

export const fetchPendingMissingItems = async (locationId: string): Promise<MissingProductLog[]> => {
  const { data } = await apiClient.get('/inventory/missing-items/pending', {
    params: { locationId }
  });
  return data;
};

export const resolveMissingItem = async (id: number, productId?: string): Promise<MissingProductLog> => {
  const url = productId 
    ? `/inventory/missing-items/${id}/resolve?productId=${productId}`
    : `/inventory/missing-items/${id}/resolve`;
  const { data } = await apiClient.put(url);
  return data;
};

// POS Endpoint (could also be used in POS module, but keeping it here for simplicity)
export const logMissingItem = async (requestedName: string, requestedQty: number, locationId: string): Promise<MissingProductLog> => {
  const { data } = await apiClient.post('/pos/missing-items', { requestedName, requestedQty, locationId });
  return data;
};

export const createPosDemandAlert = async (productId: string, missingQty: number, locationId: string): Promise<void> => {
  await apiClient.post('/inventory/alerts/pos-demand', { productId, missingQty, locationId });
};

export const createProductAdditionRequest = async (request: {
  missingLogId?: number;
  requestedName: string;
  description?: string;
  requestingLocationId: string;
}): Promise<any> => {
  const { data } = await apiClient.post('/product-requests', request);
  return data;
};
