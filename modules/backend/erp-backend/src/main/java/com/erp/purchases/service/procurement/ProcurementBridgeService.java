package com.erp.purchases.service.procurement;

import com.erp.inventory.entity.StockRequest;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.repository.StockRequestRepository;
import com.erp.inventory.service.StockRequestService;
import com.erp.purchases.dto.rfq.PODTO;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.repository.*;
import com.erp.purchases.service.rfq.RFQService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProcurementBridgeService {

    private final StockRequestRepository stockRequestRepository;
    private final StockRequestService stockRequestService;
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final RFQService rfqService;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;

    @Transactional
    public RFQ convertStockRequestToRFQ(UUID stockRequestId, List<Long> supplierIds, Long userId) {
        StockRequest stockRequest = stockRequestRepository.findById(stockRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Request not found: " + stockRequestId));

        if (stockRequest.getCurrentState() != RequestState.NEEDS_PURCHASE) {
            throw new IllegalStateException("Stock Request is not in NEEDS_PURCHASE state: " + stockRequest.getCurrentState());
        }

        LocalDate createdDate = LocalDate.now();
        rfqRepository.syncSequence();
        rfqRepository.insertRFQ(userId, createdDate, "DRAFT");
        Long newRfqId = rfqRepository.getLastInsertedId();

        if (supplierIds != null && !supplierIds.isEmpty()) {
            for (Long supplierId : supplierIds) {
                rfqRepository.insertInvitedSupplier(newRfqId, supplierId);
            }
        }

        RFQ rfq = rfqRepository.findById(newRfqId)
                .orElseThrow(() -> new RuntimeException("Failed to retrieve newly created RFQ"));

        RFQItem item = new RFQItem();
        item.setRfq(rfq);
        item.setProductId(stockRequest.getProduct().getId());
        item.setQty(stockRequest.getRequestedQuantity());
        rfqItemRepository.save(item);

        // Update RFQ status to OPEN (which is PENDING_APPROVAL in Java enums usually)
        rfqRepository.updateStatusById(newRfqId, "OPEN");

        // Link RFQ to StockRequest
        stockRequest.setRfqId(newRfqId);
        stockRequestRepository.save(stockRequest);

        return rfq;
    }

    @Transactional
    public PODTO convertRFQToPO(Long rfqId) {
        PODTO poDto = rfqService.convertRFQToPO(rfqId);

        // Find linked StockRequests and transition them to ORDERED
        List<StockRequest> requests = stockRequestRepository.findByRfqId(rfqId);
        for (StockRequest req : requests) {
            req.setPoId(poDto.getPoId());
            stockRequestRepository.save(req);
            stockRequestService.sendEvent(req.getId(), RequestEvent.ORDER);
        }

        return poDto;
    }

    @Transactional
    public Long convertStockRequestToPO(UUID stockRequestId, Long supplierId, Long userId) {
        StockRequest stockRequest = stockRequestRepository.findById(stockRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Request not found: " + stockRequestId));

        if (stockRequest.getCurrentState() != RequestState.NEEDS_PURCHASE) {
            throw new IllegalStateException("Stock Request is not in NEEDS_PURCHASE state: " + stockRequest.getCurrentState());
        }

        LocalDate orderDate = LocalDate.now();
        LocalDate expectedDate = orderDate.plusDays(7); // Default 7 days lead time

        purchaseOrderRepository.insertPO(
                null,
                orderDate,
                expectedDate,
                supplierId.intValue(),
                userId.intValue(),
                "DRAFT",
                0,
                null
        );

        Long newPoId = purchaseOrderRepository.getLastInsertedId();

        // Create PO item
        purchaseOrderItemRepository.insertItem(
                newPoId,
                stockRequest.getProduct().getId(),
                0, // unit price unknown
                stockRequest.getRequestedQuantity(),
                java.math.BigDecimal.ZERO
        );

        // Update StockRequest to ORDERED
        stockRequest.setPoId(newPoId);
        stockRequestRepository.save(stockRequest);
        stockRequestService.sendEvent(stockRequest.getId(), RequestEvent.ORDER);

        return newPoId;
    }
}
