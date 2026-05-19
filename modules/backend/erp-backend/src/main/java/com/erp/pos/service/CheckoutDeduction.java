package com.erp.pos.service;

/**
 * Result of FEFO stock deduction for one cart line during POS checkout.
 */
public record CheckoutDeduction(
        Integer productId,
        Integer primaryBatchId
) {
}
