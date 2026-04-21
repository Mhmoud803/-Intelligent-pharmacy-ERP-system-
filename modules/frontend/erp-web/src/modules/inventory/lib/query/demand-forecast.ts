import { useMutation, useQuery } from '@tanstack/react-query';
import { toast } from 'sonner';
import {
  demandForecastApi,
  type ForecastProductItem,
  type ForecastRequest,
  type ForecastResponse,
} from '../api/demand-forecast';

/**
 * Fetch the list of products the AI model knows about.
 * Used by the autocomplete combobox so the user can pick by Arabic name
 * while we send the model's internal `product_code` to the forecast API.
 *
 * Pass `useMock=true` to return a small bundled mock list for offline demos.
 */
export const useForecastProducts = (useMock: boolean = false) => {
  return useQuery<ForecastProductItem[]>({
    queryKey: ['forecast', 'products', { useMock }],
    queryFn: () => demandForecastApi.listProducts(useMock),
    staleTime: 5 * 60 * 1000, // 5 minutes — the catalog barely changes
    refetchOnWindowFocus: false,
    retry: 1,
  });
};

/**
 * Mutation hook that runs a demand forecast.
 * We use a mutation (not a query) because the forecast is an on-demand,
 * user-triggered action with a non-idempotent payload.
 *
 * Pass `{ useMock: true }` on the mutate variables to bypass the backend
 * and return realistic mock data.
 */
export const useRunForecast = () => {
  return useMutation<
    ForecastResponse,
    unknown,
    { request: ForecastRequest; useMock?: boolean }
  >({
    mutationFn: ({ request, useMock }) =>
      demandForecastApi.runForecast(request, useMock),
    onError: (error: any) => {
      // `runForecast` already extracts a user-friendly Arabic-safe message.
      const msg = error?.message || 'تعذّر الاتصال بخدمة التنبؤ';
      toast.error(`فشل تشغيل التنبؤ: ${msg}`);
    },
  });
};
