package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.dto.po.PurchaseOrderItemDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.service.po.PurchaseOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ExternalPOReceivingService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderService purchaseOrderService;
    private final StockLevelRepository stockLevelRepository;
    private final BatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;

    public ExternalPOReceivingService(PurchaseOrderRepository purchaseOrderRepository,
                                      PurchaseOrderService purchaseOrderService,
                                      StockLevelRepository stockLevelRepository,
                                      BatchRepository batchRepository,
                                      ProductRepository productRepository,
                                      LocationRepository locationRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderService = purchaseOrderService;
        this.stockLevelRepository = stockLevelRepository;
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getPOsReadyForReceiving() {
        return purchaseOrderRepository.findByStatus(PurchaseOrderStatus.READY_FOR_RECEIVING)
                .stream()
                .map(po -> purchaseOrderService.getPurchaseOrderById(po.getPoId()))
                .collect(Collectors.toList());
    }

    @Transactional
    public void acceptPO(Long poId, UUID mainWarehouseLocationId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new RuntimeException("PO not found"));

        if (po.getStatus() != PurchaseOrderStatus.READY_FOR_RECEIVING) {
            throw new IllegalStateException("PO is not ready for receiving");
        }

        PurchaseOrderDTO poDto = purchaseOrderService.getPurchaseOrderById(poId);

        for (PurchaseOrderItemDTO item : poDto.getItems()) {
            UUID productId = item.getProductId();
            int qty = item.getQuantity();

            StockLevel stockLevel = stockLevelRepository.findByProductIdAndLocationId(productId, mainWarehouseLocationId)
                    .orElseGet(() -> {
                        StockLevel newLevel = new StockLevel();
                        newLevel.setProduct(productRepository.getReferenceById(productId));
                        newLevel.setLocation(locationRepository.getReferenceById(mainWarehouseLocationId));
                        newLevel.setOnHandQuantity(0);
                        newLevel.setMinStockLevel(0);
                        newLevel.setStockType("AVAILABLE");
                        return newLevel;
                    });

            stockLevel.setOnHandQuantity(stockLevel.getOnHandQuantity() + qty);
            stockLevelRepository.save(stockLevel);

            Batch newBatch = new Batch();
            newBatch.setProduct(stockLevel.getProduct());
            newBatch.setBatchNumber("BATCH-" + po.getPoNumber() + "-" + productId.toString().substring(0, 4));
            newBatch.setReceivingDate(LocalDate.now());
            newBatch.setExpiryDate(LocalDate.now().plusYears(1));
            newBatch.setCost(item.getUnitPrice() != null ? item.getUnitPrice().intValue() : 0);
            batchRepository.save(newBatch);
        }

        po.setStatus(PurchaseOrderStatus.RECEIVED);
        purchaseOrderRepository.save(po);
    }

    @Transactional
    public void declinePO(Long poId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new RuntimeException("PO not found"));

        if (po.getStatus() != PurchaseOrderStatus.READY_FOR_RECEIVING) {
            throw new IllegalStateException("PO is not ready for receiving");
        }

        po.setStatus(PurchaseOrderStatus.RETURNED_TO_SUPPLIER);
        purchaseOrderRepository.save(po);
    }
}
