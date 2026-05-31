package com.erp.inventory.dto;

import java.util.UUID;

/**
 * Lightweight product payload for the POS cashier screen.
 */
public record PosProductResponseDTO(
        UUID productId,
        String name,
        String barcode,
        Integer sellingPrice,
        int availableStock
) {
}
