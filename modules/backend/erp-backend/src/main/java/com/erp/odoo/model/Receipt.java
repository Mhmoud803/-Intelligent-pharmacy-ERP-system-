package com.erp.odoo.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Local finalized POS sale payload pushed to Odoo {@code pos.order}.
 */
@Getter
@Builder
public class Receipt {

    /** Local sale / receipt identifier (for logging and {@code pos_reference}). */
    private final Long localSaleId;

    private final String posReference;

    private final BigDecimal amountTotal;

    /**
     * Odoo {@code pos.session} id. When null, {@link com.erp.odoo.config.OdooProperties#getDefaultPosSessionId()}
     * is used during sync.
     */
    private final Integer sessionId;

    @Builder.Default
    private final List<ReceiptLine> lines = new ArrayList<>();
}
