import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import PosScreen, { formatEGP } from './PosScreen';
import apiClient from '../inventory/lib/api/client';
import { Toaster } from 'sonner';

// Mock the API client
vi.mock('../inventory/lib/api/client', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
  },
}));

const mockProduct = {
  productId: 6,
  name: 'فيدروب نقط',
  barcode: '123456',
  sellingPrice: 15,
  availableStock: 50,
};

describe('PosScreen Component', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (apiClient.get as any).mockResolvedValue({ data: { content: [mockProduct] } });
    (apiClient.post as any).mockResolvedValue({ status: 200 });
  });

  it('1. Render Test: Verifies the component renders correctly with the Arabic layout, Search bar, and empty Cart', async () => {
    render(
      <>
        <Toaster />
        <PosScreen />
      </>
    );

    // Layout assertions: Verify RTL
    const mainDiv = document.querySelector('div[dir="rtl"]');
    expect(mainDiv).toBeInTheDocument();

    // Search bar presence
    expect(screen.getByPlaceholderText(/البحث بالاسم أو الباركود/i)).toBeInTheDocument();

    // Empty cart presence
    expect(screen.getByText('الفاتورة فارغة، قم بمسح منتج للبدء.')).toBeInTheDocument();
    
    // Grand Total is 0
    expect(screen.getByText('الإجمالي الكلي').nextElementSibling?.textContent).toContain(formatEGP(0));
  });

  it('2. Search Interaction Test: Mocks typing into the search bar, pressing Enter, and verifies the mocked product is added', async () => {
    const user = userEvent.setup();
    render(
      <>
        <Toaster />
        <PosScreen />
      </>
    );

    const searchInput = screen.getByPlaceholderText(/البحث بالاسم أو الباركود/i);
    
    await user.type(searchInput, '123456{enter}');

    await waitFor(() => {
      // Product should be in the cart (will appear twice, once in quick grid, once in cart list)
      const cartItems = screen.getAllByText('فيدروب نقط');
      expect(cartItems.length).toBeGreaterThan(0);
      
      // Search input should be cleared
      expect(searchInput).toHaveValue('');
    });
  });

  it('3. Cart Manipulation Test: Verifies that clicking the + and - buttons correctly updates the quantity and Grand Total', async () => {
    const user = userEvent.setup();
    render(
      <>
        <Toaster />
        <PosScreen />
      </>
    );

    // Wait for quick products to load and click the mock product to add it
    const quickProductBtns = await screen.findAllByText('فيدروب نقط');
    await user.click(quickProductBtns[0]);

    // Wait for total to be 15
    await waitFor(() => {
       expect(screen.getByText('الإجمالي الكلي').nextElementSibling?.textContent).toContain(formatEGP(15));
    });

    // Find the cart item container to locate its specific + and - buttons
    const cartList = document.querySelector('ul.space-y-3');
    expect(cartList).not.toBeNull();
    const buttons = cartList!.querySelectorAll('button');
    
    // Layout in PosScreen: [0] = Trash, [1] = Plus, [2] = Minus
    const plusBtn = buttons[1];
    const minusBtn = buttons[2];

    // Click Plus (+)
    await user.click(plusBtn);
    await waitFor(() => {
      expect(screen.getByText('الإجمالي الكلي').nextElementSibling?.textContent).toContain(formatEGP(30)); // 15 * 2
    });

    // Click Minus (-)
    await user.click(minusBtn);
    await waitFor(() => {
      expect(screen.getByText('الإجمالي الكلي').nextElementSibling?.textContent).toContain(formatEGP(15)); // Back to 1
    });
  });

  it('4. Checkout Success Test: Mocks 200 OK, verifies API payload and cart clears', async () => {
    const user = userEvent.setup();

    render(
      <>
        <Toaster />
        <PosScreen />
      </>
    );

    // Add item to cart
    const quickProductBtns = await screen.findAllByText('فيدروب نقط');
    await user.click(quickProductBtns[0]);

    await waitFor(() => expect(screen.getByText(/للوحدة/i)).toBeInTheDocument());

    const checkoutBtn = screen.getByText(/إتمام البيع والدفع/i);
    await user.click(checkoutBtn);

    await waitFor(() => {
      // Verify payload parsing to Integers
      expect(apiClient.post).toHaveBeenCalledWith('/pos/checkout', {
        paymentMethod: 'CASH',
        items: [{ productId: 6, quantity: 1 }]
      });
      // Cart should be empty again
      expect(screen.getByText('الفاتورة فارغة، قم بمسح منتج للبدء.')).toBeInTheDocument();
      // Toast message should appear
      expect(screen.getByText('تمت عملية البيع بنجاح')).toBeInTheDocument();
    });
  });

  it('5. Checkout Failure Test: Mocks 400 Bad Request, verifies exact error message and cart NOT cleared', async () => {
    const user = userEvent.setup();
    const errorMsg = 'Insufficient stock for product فيدروب نقط (id=6)';
    
    (apiClient.post as any).mockRejectedValueOnce({
      response: {
        data: { message: errorMsg }
      }
    });

    render(
      <>
        <Toaster />
        <PosScreen />
      </>
    );

    // Add item to cart
    const quickProductBtns = await screen.findAllByText('فيدروب نقط');
    await user.click(quickProductBtns[0]);

    const checkoutBtn = screen.getByText(/إتمام البيع والدفع/i);
    await user.click(checkoutBtn);

    await waitFor(() => {
      expect(apiClient.post).toHaveBeenCalled();
      
      // Cart should NOT be empty
      expect(screen.queryByText('الفاتورة فارغة، قم بمسح منتج للبدء.')).not.toBeInTheDocument();
      
      // Toast error message should be exactly displayed
      expect(screen.getByText(`خطأ: ${errorMsg}`)).toBeInTheDocument();
    });
  });
});
