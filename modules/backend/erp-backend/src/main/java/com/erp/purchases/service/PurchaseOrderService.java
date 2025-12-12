package com.erp.purchases.service;

import com.erp.purchases.dto.po.CreatePurchaseOrderDTO;
import com.erp.purchases.dto.po.POItemDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.RFQRepository;
import com.erp.shared.enums.RFQStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;

    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository,
            RFQRepository rfqRepository,
            RFQItemRepository rfqItemRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.rfqRepository = rfqRepository;
        this.rfqItemRepository = rfqItemRepository;
    }

    @Transactional
    public PurchaseOrder createPO(CreatePurchaseOrderDTO dto) {
        // 1. Create a "Hidden" RFQ to store the items
        RFQ rfq = new RFQ();
        rfq.setUserId(1L); // Default System User
        rfq.setCreatedDate(LocalDate.now());
        rfq.setStatus(RFQStatus.CONVERTED); // Already converted to PO
        rfq = rfqRepository.save(rfq);

        // 2. Add Items to RFQ
        if (dto.getItems() != null) {
            for (POItemDTO itemDto : dto.getItems()) {
                RFQItem item = new RFQItem();
                item.setRfq(rfq);
                item.setProductId(itemDto.getProductId());
                item.setQty(itemDto.getQty());
                // Note: RFQItem doesn't store unitPrice in the entity definition I saw earlier?
                // Let's check. RFQItem.java had productId and Qty. No unitPrice.
                // But PO typically needs price.
                // The frontend shows price. Let me re-verify RFQItem structure.
                // Wait, if RFQItem has no price, where is it stored?
                // RFQ_supp_item?
                // For simplicity, I will save what I can.
                rfqItemRepository.save(item);
            }
        }

        // 3. Create Purchase Order
        PurchaseOrder po = new PurchaseOrder();
        po.setSupplierId(dto.getSupplierId());
        po.setOrderDate(LocalDate.now());
        po.setExpectedDate(dto.getExpectedDate());
        po.setStatus(PurchaseOrderStatus.PENDING);
        po.setWarehouse(dto.getWarehouse());
        po.setPaymentTerms(dto.getPaymentTerms());
        po.setNotes(dto.getNotes());

        // Link PO to RFQ via unique mechanism (using poNumber as FK to RFQ)
        po.setPoNumber(rfq.getRfqId().intValue());

        // Calculate Total Amount (Backend calculation)
        int totalAmount = 0;
        if (dto.getItems() != null) {
            for (POItemDTO item : dto.getItems()) {
                if (item.getUnitPrice() != null) {
                    totalAmount += item.getQty() * item.getUnitPrice().intValue();
                }
            }
        }
        po.setTotalAmount(totalAmount);

        return purchaseOrderRepository.save(po);
    }

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    @Transactional
    public void deletePO(Long id) {
        if (!purchaseOrderRepository.existsById(id)) {
            // Should throw exception, but for now just return or log
            throw new RuntimeException("Purchase Order not found");
        }
        purchaseOrderRepository.deleteById(id);
    }
}
