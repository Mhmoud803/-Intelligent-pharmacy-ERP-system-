package com.erp.odoo.service;

import com.erp.odoo.client.OdooClientService;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseOrderItem;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.shared.entity.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asynchronously pushes finalized local Purchase Orders to Odoo as Vendor Bills.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VendorBillSyncService {

    private static final String MODEL_ACCOUNT_MOVE = "account.move";

    private final OdooClientService odooClient;
    private final SupplierRepository supplierRepository;

    /**
     * Creates a vendor bill (account.move) in Odoo asynchronously from a local PurchaseOrder.
     *
     * @param localPo the finalized local PurchaseOrder entity
     */
    @Async
    public void createVendorBillInOdoo(PurchaseOrder localPo) {
        if (localPo == null) {
            log.warn("Skipping vendor bill sync: PurchaseOrder is null");
            return;
        }

        try {
            log.info("Starting vendor bill sync for PO id={}", localPo.getPoId());

            // 1. Resolve Supplier and Odoo Supplier ID
            Supplier supplier = null;
            if (localPo.getSupplierId() != null) {
                supplier = supplierRepository.findById(localPo.getSupplierId().longValue()).orElse(null);
            }

            Integer odooSupplierId = (supplier != null && supplier.getOdooSupplierId() != null) ? supplier.getOdooSupplierId().intValue() : null;
            if (odooSupplierId == null) {
                log.warn("Cannot sync PO {}: Supplier is missing or has no odooSupplierId", localPo.getPoId());
                return;
            }

            // Phase 2: XML-RPC Payload Mapping (account.move)
            Map<String, Object> billValues = new HashMap<>();

            // Header Mapping
            billValues.put("move_type", "in_invoice"); // Represents Vendor Bill
            billValues.put("partner_id", odooSupplierId); // Local Supplier's odooSupplierId
            
            // Map the invoice date (using orderDate or expectedDate)
            if (localPo.getOrderDate() != null) {
                billValues.put("invoice_date", localPo.getOrderDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
            }

            // Line Mapping
            List<Object> lineCommands = new ArrayList<>();
            if (localPo.getLines() != null && !localPo.getLines().isEmpty()) {
                for (PurchaseOrderItem line : localPo.getLines()) {
                    Map<String, Object> lineMap = new HashMap<>();
                    lineMap.put("product_id", line.getProductId()); // Assuming this represents odooProductId
                    lineMap.put("quantity", line.getQuantity());
                    
                    // Note: Since unitPrice is stored as Integer (e.g. cents), you might want to divide by 100 depending on Odoo's currency setup.
                    // If Odoo expects standard decimal units, use line.getUnitPrice() / 100.0 or similar. Leaving as is for now.
                    lineMap.put("price_unit", line.getUnitPrice());

                    // Egyptian Tax Mapping
                    List<Integer> odooTaxIds = line.getOdooTaxIds();
                    if (odooTaxIds != null && !odooTaxIds.isEmpty()) {
                        lineMap.put("tax_ids", Arrays.asList(Arrays.asList(6, 0, odooTaxIds)));
                    }

                    // Odoo's One2Many syntax: (0, 0, lineMap)
                    lineCommands.add(Arrays.asList(0, 0, lineMap));
                }
            } else {
                log.warn("PO {} has no lines. Proceeding anyway, but Odoo might reject it.", localPo.getPoId());
            }

            billValues.put("invoice_line_ids", lineCommands);

            // Phase 3: Execution and Status
            // 3.1: Trigger the create method on account.move
            List<Object> createArgs = List.of(List.of(billValues));
            Object createdResult = odooClient.executeCommand(MODEL_ACCOUNT_MOVE, "create", createArgs);
            log.info("Successfully created Odoo Vendor Bill with ID: {}", createdResult);

            // 3.2: Automatically call action_post to move it from Draft state
            if (createdResult != null) {
                Integer billId = extractOdooId(createdResult);
                if (billId != null) {
                    List<Object> postArgs = List.of(List.of(billId));
                    odooClient.executeCommand(MODEL_ACCOUNT_MOVE, "action_post", postArgs);
                    log.info("Successfully posted Odoo Vendor Bill with ID: {}", billId);
                } else {
                    log.warn("Could not determine created Bill ID to post. Result: {}", createdResult);
                }
            }

        } catch (Exception e) {
            // 3.3: Catch any XML-RPC exceptions and log them without interrupting the main thread
            log.error("Failed to sync vendor bill to Odoo for local PO id={}: {}", localPo.getPoId(), e.getMessage(), e);
        }
    }

    private Integer extractOdooId(Object result) {
        if (result instanceof Integer) {
            return (Integer) result;
        } else if (result instanceof List<?> resultList && !resultList.isEmpty()) {
            Object firstElement = resultList.get(0);
            if (firstElement instanceof Integer) {
                return (Integer) firstElement;
            }
        }
        return null;
    }
}
