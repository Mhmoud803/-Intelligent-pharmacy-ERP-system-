package com.erp.pos.service;

import com.erp.pos.dto.CartItemDTO;

import java.util.List;

/**
 * Bridges POS checkout with inventory batch deduction (FEFO).
 */
public interface InventoryIntegrationService {

    /**
     * Deducts on-hand stock for each cart line at the given location.
     *
     * @throws com.erp.warehouse.exception.InsufficientStockException when stock is insufficient
     */
    List<CheckoutDeduction> deductForCheckout(List<CartItemDTO> items, Integer locationId);
}
