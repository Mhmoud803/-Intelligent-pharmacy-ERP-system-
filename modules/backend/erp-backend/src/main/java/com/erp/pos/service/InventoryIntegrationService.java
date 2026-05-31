package com.erp.pos.service;

import com.erp.pos.dto.CartItemDTO;

import java.util.List;
import java.util.UUID;

/**
 * Bridges POS checkout with inventory batch deduction (FEFO).
 */
public interface InventoryIntegrationService {

    /**
     * Deducts on-hand stock for each cart line at the given location.
     *
     * @throws com.erp.warehouse.exception.InsufficientStockException when stock is insufficient
     */
    List<CheckoutDeduction> deductForCheckout(List<CartItemDTO> items, UUID locationId);

    /**
     * Adds incoming stock to inventory from a PO receipt.
     */
    void addBatchesFromReceipt(List<com.erp.purchases.dto.po.POReceiptItemDTO> items, UUID locationId);
}
