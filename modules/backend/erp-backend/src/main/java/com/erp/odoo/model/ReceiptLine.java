package com.erp.odoo.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Single line on a local POS receipt, mapped to Odoo {@code pos.order.line}.
 */
@Getter
@Builder
public class ReceiptLine {

    /** Odoo {@code product.product} id (not the local ERP product id). */
    private final int odooProductId;

    private final BigDecimal qty;

    private final BigDecimal priceUnit;

    private final BigDecimal priceSubtotal;
}
