package com.erp.odoo.service;

import com.erp.odoo.client.OdooClientService;
import com.erp.odoo.config.OdooProperties;
import com.erp.odoo.model.Receipt;
import com.erp.odoo.model.ReceiptLine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asynchronously pushes finalized local POS receipts to Odoo {@code pos.order}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdooPosSyncService {

    private static final String MODEL_POS_ORDER = "pos.order";

    private final OdooClientService odooClient;
    private final OdooProperties odooProperties;

    /**
     * Creates a {@code pos.order} in Odoo from a finalized local receipt.
     * Runs on a background thread so checkout is not blocked.
     */
    @Async
    public void syncReceiptToOdoo(Receipt localReceipt) {
        if (localReceipt == null) {
            log.warn("Skipping Odoo POS sync: receipt is null");
            return;
        }
        if (localReceipt.getLines() == null || localReceipt.getLines().isEmpty()) {
            log.warn("Skipping Odoo POS sync for local sale {}: no line items",
                    localReceipt.getLocalSaleId());
            return;
        }

        try {
            Map<String, Object> orderValues = buildPosOrderPayload(localReceipt);
            List<Object> args = List.of(orderValues);

            Object result = odooClient.executeCommand(MODEL_POS_ORDER, "create", args);
            log.info("Synced local POS sale {} to Odoo pos.order id={}",
                    localReceipt.getLocalSaleId(), result);
        } catch (Exception e) {
            log.error("Failed to sync local POS sale {} to Odoo: {}",
                    localReceipt.getLocalSaleId(), e.getMessage(), e);
        }
    }

    /**
     * Builds the Odoo {@code pos.order} create payload, including One2many {@code lines}
     * commands {@code [0, 0, lineVals]} per Odoo external API conventions.
     */
    Map<String, Object> buildPosOrderPayload(Receipt localReceipt) {
        Map<String, Object> order = new HashMap<>();

        int sessionId = localReceipt.getSessionId() != null
                ? localReceipt.getSessionId()
                : odooProperties.getDefaultPosSessionId();
        order.put("session_id", sessionId);

        BigDecimal amountTotal = localReceipt.getAmountTotal();
        if (amountTotal != null) {
            order.put("amount_total", toOdooDecimal(amountTotal));
            order.put("amount_paid", toOdooDecimal(amountTotal));
        }

        if (localReceipt.getPosReference() != null) {
            order.put("pos_reference", localReceipt.getPosReference());
        } else if (localReceipt.getLocalSaleId() != null) {
            order.put("pos_reference", "ERP-" + localReceipt.getLocalSaleId());
        }

        List<Object> lineCommands = new ArrayList<>();
        for (ReceiptLine line : localReceipt.getLines()) {
            lineCommands.add(buildLineCommand(line));
        }
        order.put("lines", lineCommands);

        return order;
    }

    /**
     * Odoo One2many create command: {@code (0, 0, values)} sent as {@code [0, 0, values]} over XML-RPC.
     */
    private static List<Object> buildLineCommand(ReceiptLine line) {
        Map<String, Object> itemMap = new HashMap<>();
        itemMap.put("product_id", line.getOdooProductId());
        itemMap.put("qty", toOdooDecimal(line.getQty()));
        itemMap.put("price_unit", toOdooDecimal(line.getPriceUnit()));
        itemMap.put("price_subtotal", toOdooDecimal(line.getPriceSubtotal()));
        return Arrays.asList(0, 0, itemMap);
    }

    private static double toOdooDecimal(BigDecimal value) {
        if (value == null) {
            return 0.0d;
        }
        return value.doubleValue();
    }
}
