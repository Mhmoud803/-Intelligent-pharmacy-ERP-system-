// Vitest + React Testing Library global setup.
// Loaded once per worker via vite.config.ts `test.setupFiles`.

import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, vi } from 'vitest';

// Render cleanup between tests.
afterEach(() => {
  cleanup();
});

// jsdom does not implement matchMedia; Radix / next-themes probe it.
if (typeof window !== 'undefined' && !window.matchMedia) {
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: vi.fn().mockImplementation((query: string) => ({
      matches: false,
      media: query,
      onchange: null,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      addListener: vi.fn(),
      removeListener: vi.fn(),
      dispatchEvent: vi.fn(),
    })),
  });
}

// jsdom lacks IntersectionObserver; some Radix components use it.
if (typeof window !== 'undefined' && !(window as any).IntersectionObserver) {
  class FakeIO {
    observe() {}
    unobserve() {}
    disconnect() {}
    takeRecords() {
      return [];
    }
  }
  (window as any).IntersectionObserver = FakeIO;
  (globalThis as any).IntersectionObserver = FakeIO;
}

// jsdom lacks ResizeObserver; Recharts / Radix use it.
if (typeof window !== 'undefined' && !(window as any).ResizeObserver) {
  class FakeRO {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
  (window as any).ResizeObserver = FakeRO;
  (globalThis as any).ResizeObserver = FakeRO;
}
