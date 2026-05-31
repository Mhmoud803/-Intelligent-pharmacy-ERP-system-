package com.erp.pos.service;

/**
 * Result of FEFO stock deduction for one cart line during POS checkout.
 */
import java.util.UUID;

public record CheckoutDeduction(
        UUID productId,
        UUID primaryBatchId
) {
}
