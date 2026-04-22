/**
 * Unit tests for LandingPage — the module selector at `/`.
 *
 * The three tiles are effectively buttons that route the user into the
 * Purchases, Inventory, and Warehouse modules. Each must:
 *   • render with the correct Arabic label,
 *   • be placed inside an RTL container (`dir="rtl"`),
 *   • navigate to the right route when clicked.
 */
import { describe, it, expect } from 'vitest';
import userEvent from '@testing-library/user-event';
import LandingPage from './LandingPage';
import { renderWithProviders, screen } from '../test/utils';

// Simple sentinel components to assert navigation without rendering the
// real heavy dashboards in this unit test.
const Sentinel = ({ id }: { id: string }) => <div data-testid={`page-${id}`}>{id}</div>;

function setup(initialRoute = '/') {
  return renderWithProviders(<LandingPage />, {
    route: initialRoute,
    routes: [
      { path: '/', element: <LandingPage /> },
      { path: '/purchases/dashboard', element: <Sentinel id="purchases" /> },
      { path: '/inventory/dashboard', element: <Sentinel id="inventory" /> },
      { path: '/warehouse', element: <Sentinel id="warehouse" /> },
    ],
  });
}

describe('<LandingPage />', () => {
  it('renders the Arabic heading and three module tiles', () => {
    setup();

    expect(screen.getByRole('heading', { name: /نظام ERP الصيدلية/ }))
      .toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /^المشتريات$/ })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /^المخزون$/ })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /^المستودعات$/ })).toBeInTheDocument();
  });

  it('wraps the layout in an RTL container', () => {
    const { container } = setup();
    const rtlRoot = container.querySelector('[dir="rtl"]');
    expect(rtlRoot).not.toBeNull();
    expect(rtlRoot).toContainElement(
      screen.getByRole('heading', { name: /نظام ERP الصيدلية/ }),
    );
  });

  it('routes to /purchases/dashboard when the Purchases tile is clicked', async () => {
    const user = userEvent.setup();
    setup();

    await user.click(screen.getByText(/الذهاب إلى المشتريات/));

    expect(screen.getByTestId('page-purchases')).toBeInTheDocument();
  });

  it('routes to /inventory/dashboard when the Inventory tile is clicked', async () => {
    const user = userEvent.setup();
    setup();

    await user.click(screen.getByText(/الذهاب إلى المخزون/));

    expect(screen.getByTestId('page-inventory')).toBeInTheDocument();
  });

  it('routes to /warehouse when the Warehouse tile is clicked', async () => {
    const user = userEvent.setup();
    setup();

    await user.click(screen.getByText(/الذهاب إلى المستودعات/));

    expect(screen.getByTestId('page-warehouse')).toBeInTheDocument();
  });
});
