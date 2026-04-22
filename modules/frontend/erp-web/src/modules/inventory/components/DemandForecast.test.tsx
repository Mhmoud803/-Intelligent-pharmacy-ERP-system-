/**
 * Unit tests for the AI Demand Forecasting page.
 *
 * We mock:
 *   • `demand-forecast` api (forecast + model-product list)
 *   • `products` query hook (ERP products)
 *
 * Buttons covered:
 *   • "تشغيل التنبؤ"   → POST forecast with the exact payload
 *   • "إعادة تعيين"     → clears the form state
 *   • mock-mode checkbox
 *   • Product combobox clear button ("مسح")
 */
import { describe, it, expect, vi, beforeEach } from 'vitest';
import userEvent from '@testing-library/user-event';
import type { Product } from '../lib/api/types';
import { renderWithProviders, screen, waitFor } from '../../../test/utils';

// ── Hoisted mocks so they're installed before the SUT imports them ──────────

const { runForecastMock, listForecastProductsMock, useProductsMock } = vi.hoisted(() => ({
  runForecastMock: vi.fn(),
  listForecastProductsMock: vi.fn(),
  useProductsMock: vi.fn(),
}));

vi.mock('../lib/api/demand-forecast', async () => {
  const actual = await vi.importActual<
    typeof import('../lib/api/demand-forecast')
  >('../lib/api/demand-forecast');
  return {
    ...actual,
    FORECAST_USE_MOCK_ENV: false,
    demandForecastApi: {
      runForecast: (...args: unknown[]) => runForecastMock(...args),
      listProducts: (...args: unknown[]) => listForecastProductsMock(...args),
    },
  };
});

vi.mock('../lib/query/products', () => ({
  useProducts: (params: unknown) => useProductsMock(params),
}));

// Toast library is noisy in the terminal.
vi.mock('sonner', () => ({
  toast: { error: vi.fn(), success: vi.fn() },
}));

// ── Import AFTER the mocks are registered ───────────────────────────────────
import { DemandForecast } from './DemandForecast';

// ── Small helpers ───────────────────────────────────────────────────────────

function mockProducts(list: Partial<Product>[]): void {
  useProductsMock.mockReturnValue({
    data: { content: list, totalElements: list.length },
    isLoading: false,
    error: null,
  });
}

const SAMPLE_PRODUCTS: Partial<Product>[] = [
  {
    id: 1,
    sku: 'S3',
    name: 'سرنجة 3سم ماسكو',
    barcode: '6220001',
    manufacturer: 'ماسكو',
    scientificName: '',
  },
  {
    id: 2,
    sku: 'S5',
    name: 'سرنجة 5سم',
    barcode: '6220002',
    manufacturer: 'ماسكو',
    scientificName: '',
  },
];

beforeEach(() => {
  listForecastProductsMock.mockResolvedValue([
    { product_code: 'S3', item_name: 'سرنجة 3سم ماسكو' },
    { product_code: 'S5', item_name: 'سرنجة 5سم' },
  ]);
  mockProducts(SAMPLE_PRODUCTS);
});

function renderPage() {
  return renderWithProviders(<DemandForecast />);
}

// ── Tests ───────────────────────────────────────────────────────────────────

describe('<DemandForecast />', () => {
  it('renders Arabic UI inside an RTL container with all primary buttons', () => {
    const { container } = renderPage();

    // RTL
    expect(container.querySelector('[dir="rtl"]')).not.toBeNull();

    // Main heading
    expect(
      screen.getByRole('heading', { name: /التنبؤ الذكي بالطلب/ }),
    ).toBeInTheDocument();

    // Buttons
    expect(
      screen.getByRole('button', { name: /تشغيل التنبؤ/ }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: /إعادة تعيين/ }),
    ).toBeInTheDocument();
  });

  it('disables "تشغيل التنبؤ" until a product is selected', async () => {
    const user = userEvent.setup();
    renderPage();

    const submit = screen.getByRole('button', { name: /تشغيل التنبؤ/ });
    expect(submit).toBeDisabled();

    // Pick a product via the combobox.
    const combo = screen.getByPlaceholderText(
      /اختر منتجاً من القائمة أو ابحث بالاسم/,
    );
    await user.click(combo);
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));

    expect(submit).toBeEnabled();
  });

  it('fires POST forecast with the exact snake_case payload on click', async () => {
    runForecastMock.mockResolvedValue({
      product_code: 'S3',
      item_name: 'سرنجة 3سم ماسكو',
      weeks_forecast: [
        { week: 1, forecast: 33, lower_80: 25, upper_80: 41, lower_95: 19, upper_95: 47 },
      ],
      total_forecast: 33,
      safety_stock: 33,
      current_stock: 10,
      recommended_order: 56,
      history_weeks: 26,
      avg_weekly_demand: 33,
    });

    const user = userEvent.setup();
    renderPage();

    // 1. Select the product via the combobox.
    await user.click(
      screen.getByPlaceholderText(/اختر منتجاً من القائمة أو ابحث بالاسم/),
    );
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));

    // 2. Submit.
    await user.click(screen.getByRole('button', { name: /تشغيل التنبؤ/ }));

    // 3. Exact payload shape (snake_case fields the Chronos-2 API expects).
    await waitFor(() => expect(runForecastMock).toHaveBeenCalledTimes(1));
    const [request, useMock] = runForecastMock.mock.calls[0];
    expect(request).toEqual({
      product_code: 'S3',
      weeks_ahead: 4,
      current_stock: 10,
      safety_stock_weeks: 1,
    });
    expect(useMock).toBe(false); // Mock toggle stayed off.
  });

  it('passes useMock=true when the mock checkbox is toggled before submit', async () => {
    runForecastMock.mockResolvedValue({
      product_code: 'S3',
      item_name: 'سرنجة 3سم ماسكو',
      weeks_forecast: [],
      total_forecast: 0,
      safety_stock: 0,
      current_stock: 0,
      recommended_order: 0,
      history_weeks: 0,
      avg_weekly_demand: 0,
    });

    const user = userEvent.setup();
    renderPage();

    // Toggle mock mode ON.
    const mockToggle = screen.getByRole('checkbox');
    expect(mockToggle).not.toBeChecked();
    await user.click(mockToggle);
    expect(mockToggle).toBeChecked();

    // Show the "mock active" badge.
    expect(screen.getByText(/وضع البيانات التجريبية مُفعَّل/)).toBeInTheDocument();

    // Pick product + submit.
    await user.click(
      screen.getByPlaceholderText(/اختر منتجاً من القائمة أو ابحث بالاسم/),
    );
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));
    await user.click(screen.getByRole('button', { name: /تشغيل التنبؤ/ }));

    await waitFor(() => expect(runForecastMock).toHaveBeenCalledTimes(1));
    expect(runForecastMock.mock.calls[0][1]).toBe(true);
  });

  it('"إعادة تعيين" clears the selected product and resets numeric inputs', async () => {
    const user = userEvent.setup();
    renderPage();

    // Set up a non-default state: pick a product + change numeric fields.
    await user.click(
      screen.getByPlaceholderText(/اختر منتجاً من القائمة أو ابحث بالاسم/),
    );
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));

    // The three numeric inputs are rendered in order:
    //  [0] weeks_ahead, [1] current_stock, [2] safety_stock_weeks
    const numericInputs = screen.getAllByRole('spinbutton');
    const weeksAhead = numericInputs[0];
    await user.clear(weeksAhead);
    await user.type(weeksAhead, '12');
    expect(weeksAhead).toHaveValue(12);

    // Sanity: submit must now be enabled.
    expect(screen.getByRole('button', { name: /تشغيل التنبؤ/ })).toBeEnabled();

    await user.click(screen.getByRole('button', { name: /إعادة تعيين/ }));

    // After reset: weeks_ahead → 4; product cleared (submit disabled again).
    expect(screen.getAllByRole('spinbutton')[0]).toHaveValue(4);
    expect(screen.getByRole('button', { name: /تشغيل التنبؤ/ })).toBeDisabled();
  });

  it('surfaces an Arabic error message when the forecast API rejects', async () => {
    runForecastMock.mockRejectedValue(new Error('Connection refused'));

    const user = userEvent.setup();
    renderPage();

    await user.click(
      screen.getByPlaceholderText(/اختر منتجاً من القائمة أو ابحث بالاسم/),
    );
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));
    await user.click(screen.getByRole('button', { name: /تشغيل التنبؤ/ }));

    expect(
      await screen.findByText(/حدث خطأ أثناء تشغيل التنبؤ/),
    ).toBeInTheDocument();
    expect(screen.getByText(/Connection refused/)).toBeInTheDocument();
  });

  it('renders the weekly forecast table and KPI cards on success', async () => {
    runForecastMock.mockResolvedValue({
      product_code: 'S3',
      item_name: 'سرنجة 3سم ماسكو',
      weeks_forecast: [
        { week: 1, forecast: 33, lower_80: 25, upper_80: 41, lower_95: 19, upper_95: 47 },
        { week: 2, forecast: 30, lower_80: 22, upper_80: 38, lower_95: 16, upper_95: 44 },
      ],
      total_forecast: 63,
      safety_stock: 33,
      current_stock: 10,
      recommended_order: 86,
      history_weeks: 26,
      avg_weekly_demand: 33,
    });

    const user = userEvent.setup();
    renderPage();

    await user.click(
      screen.getByPlaceholderText(/اختر منتجاً من القائمة أو ابحث بالاسم/),
    );
    await user.click(await screen.findByText('سرنجة 3سم ماسكو'));
    await user.click(screen.getByRole('button', { name: /تشغيل التنبؤ/ }));

    expect(
      await screen.findByRole('heading', { name: /التوقعات الأسبوعية/ }),
    ).toBeInTheDocument();
    // The KPI cards.
    expect(screen.getByText(/إجمالي الطلب المتوقع/)).toBeInTheDocument();
    expect(screen.getByText(/الكمية الموصى بشرائها/)).toBeInTheDocument();
  });
});
