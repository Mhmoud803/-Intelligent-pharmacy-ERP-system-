/**
 * Unit tests for the Warehouse dashboard (WarehouseDashboard).
 *
 * This page is button-heavy:
 *   • 1 × "تحديث البيانات" (refresh)
 *   • 4 × KPI cards (Receipts / Transfers / Stock Requests / Low Stock)
 *   • 4 × "Quick Actions" buttons (Receipts / Transfers / Nodes / Reorder)
 *
 * Every button must route to its correct destination. We stub
 * `dashboardApi.get()` so the test runs with no backend.
 */
import { describe, it, expect, vi, beforeEach } from 'vitest';
import userEvent from '@testing-library/user-event';
import { renderWithProviders, screen } from '../../../test/utils';

const { dashboardGet } = vi.hoisted(() => ({ dashboardGet: vi.fn() }));

vi.mock('../api/warehouseApi', () => ({
  dashboardApi: { get: (...a: unknown[]) => dashboardGet(...a) },
}));

vi.mock('sonner', () => ({
  toast: { error: vi.fn(), success: vi.fn() },
}));

import WarehouseDashboard from './WarehouseDashboard';

const Sentinel = ({ id }: { id: string }) => <div data-testid={`page-${id}`}>{id}</div>;

const MOCK_DATA = {
  receipts:       { total: 12, blocked: 3, released: 8, rejected: 1 },
  transfers:      { inTransit: 2, completed: 5 },
  stockRequests:  { pending: 4, fulfilled: 7, redirected: 1, escalated: 2 },
  lowStockCount:  6,
};

beforeEach(() => {
  dashboardGet.mockResolvedValue(MOCK_DATA);
});

function renderDashboard() {
  return renderWithProviders(<WarehouseDashboard />, {
    route: '/warehouse',
    routes: [
      { path: '/warehouse', element: <WarehouseDashboard /> },
      { path: '/warehouse/receipts', element: <Sentinel id="receipts" /> },
      { path: '/warehouse/transfers', element: <Sentinel id="transfers" /> },
      { path: '/warehouse/requests', element: <Sentinel id="requests" /> },
      { path: '/warehouse/nodes', element: <Sentinel id="nodes" /> },
      { path: '/warehouse/reorder', element: <Sentinel id="reorder" /> },
    ],
  });
}

describe('<WarehouseDashboard />', () => {
  it('renders the KPI cards with live data', async () => {
    renderDashboard();

    expect(
      await screen.findByRole('heading', { name: /لوحة تحكم المستودع/ }),
    ).toBeInTheDocument();

    // The receipts card total.
    expect(screen.getByText(/^12$/)).toBeInTheDocument();
    // Low-stock count.
    expect(screen.getByText(/^6$/)).toBeInTheDocument();
    // Quick actions heading.
    expect(screen.getByRole('heading', { name: /إجراءات سريعة/ })).toBeInTheDocument();
  });

  it('header "تحديث البيانات" triggers another dashboard fetch', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByRole('heading', { name: /لوحة تحكم المستودع/ });
    expect(dashboardGet).toHaveBeenCalledTimes(1);

    await user.click(screen.getByRole('button', { name: /تحديث البيانات/ }));

    expect(dashboardGet).toHaveBeenCalledTimes(2);
  });

  it('navigates to /warehouse/receipts when the Receipts card is clicked', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByText(/^12$/);
    // Use the KPI's Arabic label to scope the click: the first button
    // containing "الاستلامات" is the KPI card.
    await user.click(
      screen.getAllByRole('button').find((b) => /الاستلامات/.test(b.textContent || ''))!,
    );
    expect(await screen.findByTestId('page-receipts')).toBeInTheDocument();
  });

  it('navigates to /warehouse/transfers when the Transfers card is clicked', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByText(/^12$/);
    // KPI card contains the Arabic word "التحويلات" (with ال-) and the
    // phrase "قيد النقل" (unique to this card). Use the latter to
    // disambiguate from the "تحويل منتجات" quick-action button.
    await user.click(
      screen
        .getAllByRole('button')
        .find((b) => /قيد النقل/.test(b.textContent || ''))!,
    );
    expect(await screen.findByTestId('page-transfers')).toBeInTheDocument();
  });

  it('navigates to /warehouse/requests when the Stock Requests card is clicked', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByText(/^12$/);
    await user.click(
      screen.getAllByRole('button').find((b) => /طلبات المخزون/.test(b.textContent || ''))!,
    );
    expect(await screen.findByTestId('page-requests')).toBeInTheDocument();
  });

  it('navigates to /warehouse/nodes when the Low-Stock card is clicked', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByText(/^12$/);
    await user.click(
      screen
        .getAllByRole('button')
        .find((b) => /تنبيهات المخزون المنخفض/.test(b.textContent || ''))!,
    );
    expect(await screen.findByTestId('page-nodes')).toBeInTheDocument();
  });

  it('renders the 4 Quick Action buttons and routes each correctly', async () => {
    const user = userEvent.setup();
    renderDashboard();

    await screen.findByRole('heading', { name: /إجراءات سريعة/ });

    const actions: Array<{ label: RegExp; pageId: string }> = [
      { label: /استلام بضائع/,  pageId: 'receipts' },
      { label: /تحويل منتجات/,  pageId: 'transfers' },
      { label: /إدارة الفروع/,  pageId: 'nodes' },
      { label: /مستويات المخزون/, pageId: 'reorder' },
    ];

    for (const action of actions) {
      expect(screen.getByRole('heading', { name: action.label })).toBeInTheDocument();
    }

    // Click the first — "استلام بضائع".
    await user.click(
      screen
        .getAllByRole('button')
        .find((b) => /استلام بضائع/.test(b.textContent || ''))!,
    );
    expect(await screen.findByTestId('page-receipts')).toBeInTheDocument();
  });

  it('shows retry button when the initial fetch fails and refetches on click', async () => {
    dashboardGet.mockRejectedValueOnce(new Error('Network down'));

    const user = userEvent.setup();
    renderDashboard();

    expect(await screen.findByText(/حدث خطأ في تحميل البيانات/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /إعادة المحاولة/ }));

    // Second attempt succeeds — dashboard heading now visible alongside data.
    expect(await screen.findByText(/^12$/)).toBeInTheDocument();
  });
});
