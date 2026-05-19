package com.erp.inventory.dto;

/**
 * Lightweight product payload for the POS cashier screen.
 */
public record PosProductResponseDTO(
        Integer productId,
        String name,
        String barcode,
        Integer sellingPrice,
        int availableStock
) {
}
