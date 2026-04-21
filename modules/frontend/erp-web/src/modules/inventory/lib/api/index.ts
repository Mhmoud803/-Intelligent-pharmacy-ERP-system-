// Export all API modules
export * from './types';
export { default as apiClient } from './client';
export { productsApi } from './products';
export { categoriesApi } from './categories';
export { ingredientsApi } from './ingredients';
export { suppliersApi } from './suppliers';
export { measurementUnitsApi } from './measurement-units';
export { locationsApi, shelvesApi } from './locations';
export { batchesApi } from './batches';
export { stockLevelsApi } from './stock-levels';
export { lowStockApi } from './low-stock';
export { demandForecastApi, FORECAST_USE_MOCK_ENV } from './demand-forecast';
export type {
  ForecastRequest,
  ForecastResponse,
  WeekForecast,
  ForecastProductItem,
  ForecastProductList,
} from './demand-forecast';
