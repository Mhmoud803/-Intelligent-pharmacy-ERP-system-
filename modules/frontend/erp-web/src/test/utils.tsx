/**
 * Shared test utilities: a custom `render` that wraps the tree in the
 * providers the app uses at runtime (QueryClient + BrowserRouter).
 *
 * Using a fresh QueryClient per test keeps React Query state isolated —
 * no cache leakage between tests.
 */
import type { ReactElement } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { render, type RenderOptions } from '@testing-library/react';

export function buildQueryClient(): QueryClient {
  return new QueryClient({
    defaultOptions: {
      queries: { retry: false, gcTime: 0, staleTime: 0 },
      mutations: { retry: false },
    },
  });
}

interface RenderWithProvidersOptions extends Omit<RenderOptions, 'queries'> {
  route?: string;
  routes?: Array<{ path: string; element: ReactElement }>;
  queryClient?: QueryClient;
}

/**
 * render() replacement that wraps children in QueryClientProvider +
 * MemoryRouter so every call site stays short.
 * If `routes` is supplied, children render through an actual <Routes>
 * block — useful for testing navigation from LandingPage / etc.
 */
export function renderWithProviders(
  ui: ReactElement,
  options: RenderWithProvidersOptions = {},
) {
  const { route = '/', routes, queryClient = buildQueryClient(), ...rtl } = options;

  const tree = routes ? (
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[route]}>
        <Routes>
          {routes.map((r) => (
            <Route key={r.path} path={r.path} element={r.element} />
          ))}
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>
  ) : (
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter>
    </QueryClientProvider>
  );

  return { queryClient, ...render(tree, rtl) };
}

export * from '@testing-library/react';
