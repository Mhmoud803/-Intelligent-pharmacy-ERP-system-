/**
 * Unit tests for the Warehouse ReorderPage.
 *
 * The page exposes two buttons — a header refresh button and an
 * "إعادة المحاولة" button shown after a failed initial fetch — plus
 * search/filter inputs that narrow the rendered table. All network
 * traffic is mocked via `nodesApi` from `../api/warehouseApi`.
 */
import { describe, it, expect, vi, beforeEach } from 'vitest';
import userEvent from '@testing-library/user-event';
import { renderWithProviders, screen, waitFor } from '../../../test/utils';

const { nodesApiMock } = vi.hoisted(() => ({
  nodesApiMock: { getAll: vi.fn(), getStock: vi.fn() },
}));

vi.mock('../api/warehouseApi', () => ({
  nodesApi: nodesApiMock,
}));

import ReorderPage from './ReorderPage';

const NODES = [
  { id: '1', name: 'فرع القاهرة', code: 'CAI', type: 'BRANCH' },
  { id: '2', name: 'فرع الإسكندرية', code: 'ALX', type: 'BRANCH' },
];

const STOCK_NODE_1 = [
  {
    id: 101,
    productId: 10,
    productName: 'باراسيتامول 500',
    availableQuantity: 5,
    reorderThreshold: 50,
    stockStatus: 'LOW',
  },
  {
    id: 102,
    productId: 11,
    productName: 'أموكسيسيلين 500',
    availableQuantity: 120,
    reorderThreshold: 20,
    stockStatus: 'NORMAL',
  },
];

beforeEach(() => {
  nodesApiMock.getAll.mockResolvedValue(NODES);
  nodesApiMock.getStock.mockImplementation(async (id: string) => {
    if (id === '1') return STOCK_NODE_1;
    return []; // node 2 empty
  });
});

describe('<ReorderPage />', () => {
  it('shows a loading state then renders stock rows and an RTL layout', async () => {
    renderWithProviders(<ReorderPage />);

    // Loading state first.
    expect(screen.getByText(/جاري التحميل/)).toBeInTheDocument();

    // Then rows from the mocked API.
    expect(await screen.findByText('باراسيتامول 500')).toBeInTheDocument();
    expect(screen.getByText('أموكسيسيلين 500')).toBeInTheDocument();

    // The page header + buttons.
    expect(screen.getByRole('heading', { name: /إعادة الطلب/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /تحديث/ })).toBeInTheDocument();

    // RTL is wired via the parent layout — we check the critical Arabic
    // sentinel text renders (table headers).
    expect(screen.getByText('المنتج')).toBeInTheDocument();
    expect(screen.getByText('الفرع')).toBeInTheDocument();
  });

  it('classifies stock severity correctly (critical when qty ≤ 25 % of threshold)', async () => {
    renderWithProviders(<ReorderPage />);

    // available=5, threshold=50 → ratio 0.1 → critical
    expect(await screen.findByText(/حرج/)).toBeInTheDocument();
    // available=120, threshold=20 → stockStatus='NORMAL' → آمن
    // "آمن" appears once as a KPI summary header ("مستوى آمن") and once as
    // a row badge — the row badge is what we care about.
    expect(screen.getAllByText(/آمن/).length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText(/^آمن$/)).toBeInTheDocument();
  });

  it('re-fetches node + stock data when the "تحديث" button is clicked', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ReorderPage />);

    await screen.findByText('باراسيتامول 500');
    // After first render: 1 call to getAll, 2 to getStock (one per node).
    expect(nodesApiMock.getAll).toHaveBeenCalledTimes(1);
    expect(nodesApiMock.getStock).toHaveBeenCalledTimes(2);

    await user.click(screen.getByRole('button', { name: /تحديث/ }));

    await waitFor(() => expect(nodesApiMock.getAll).toHaveBeenCalledTimes(2));
    expect(nodesApiMock.getStock).toHaveBeenCalledTimes(4);
  });

  it('filters rows by search query', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ReorderPage />);

    await screen.findByText('باراسيتامول 500');

    await user.type(
      screen.getByPlaceholderText(/بحث عن منتج أو فرع/),
      'باراسيتامول',
    );

    expect(screen.getByText('باراسيتامول 500')).toBeInTheDocument();
    expect(screen.queryByText('أموكسيسيلين 500')).not.toBeInTheDocument();
  });

  it('shows the retry button on initial failure and refetches on click', async () => {
    nodesApiMock.getAll.mockRejectedValueOnce({ message: 'خطأ في الشبكة' });
    const user = userEvent.setup();
    renderWithProviders(<ReorderPage />);

    // Error view.
    expect(await screen.findByText(/حدث خطأ/)).toBeInTheDocument();
    expect(screen.getByText(/خطأ في الشبكة/)).toBeInTheDocument();

    const retryBtn = screen.getByRole('button', { name: /إعادة المحاولة/ });
    await user.click(retryBtn);

    // After retry the data now loads.
    expect(await screen.findByText('باراسيتامول 500')).toBeInTheDocument();
  });
});
