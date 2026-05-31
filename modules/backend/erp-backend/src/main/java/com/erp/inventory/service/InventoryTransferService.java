package com.erp.inventory.service;

import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.warehouse.domain.StockTransfer;
import com.erp.warehouse.repo.StockTransferRepository;
import com.erp.warehouse.repo.InventoryWarehouseRequestRepository;
import com.erp.warehouse.domain.InventoryWarehouseRequest;
import com.erp.warehouse.service.WarehouseInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryTransferService {

    private final StockTransferRepository stockTransferRepository;
    private final StockLevelRepository stockLevelRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final InventoryWarehouseRequestRepository requestRepository;
    private final WarehouseInventoryService warehouseInventoryService;

    public InventoryTransferService(StockTransferRepository stockTransferRepository,
                                    StockLevelRepository stockLevelRepository,
                                    ProductRepository productRepository,
                                    LocationRepository locationRepository,
                                    InventoryWarehouseRequestRepository requestRepository,
                                    WarehouseInventoryService warehouseInventoryService) {
        this.stockTransferRepository = stockTransferRepository;
        this.stockLevelRepository = stockLevelRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.requestRepository = requestRepository;
        this.warehouseInventoryService = warehouseInventoryService;
    }

    @Transactional(readOnly = true)
    public List<com.erp.warehouse.dto.StockTransferDTO> getIncomingTransfers(UUID locationId) {
        return stockTransferRepository.findByDestinationInventoryIdAndStatus(locationId, "IN_TRANSIT").stream().map(transfer -> {
            String productName = transfer.getProductId() != null 
                ? productRepository.findById(transfer.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown") 
                : "Unknown";

            return new com.erp.warehouse.dto.StockTransferDTO(
                    transfer.getId(),
                    transfer.getProductId(),
                    productName,
                    transfer.getSourceWarehouse().getId(),
                    transfer.getDestinationInventoryId(),
                    transfer.getQuantityTransferred(),
                    transfer.getStatus(),
                    transfer.getTransferDate()
            );
        }).toList();
    }

    @Transactional
    public void acceptTransfer(Long transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer is not IN_TRANSIT");
        }

        // 1. Change status
        transfer.setStatus("RECEIVED");
        stockTransferRepository.save(transfer);

        // 2. Increment local inventory stock
        StockLevel stockLevel = stockLevelRepository
                .findByProductIdAndLocationIdAndStockType(transfer.getProductId(), transfer.getDestinationInventoryId(), "AVAILABLE")
                .orElseGet(() -> {
                    StockLevel newLevel = new StockLevel();
                    newLevel.setProduct(productRepository.findById(transfer.getProductId()).orElseThrow());
                    newLevel.setLocation(locationRepository.findById(transfer.getDestinationInventoryId()).orElseThrow());
                    newLevel.setStockType("AVAILABLE");
                    newLevel.setOnHandQuantity(0);
                    return newLevel;
                });

        stockLevel.setOnHandQuantity((stockLevel.getOnHandQuantity() == null ? 0 : stockLevel.getOnHandQuantity()) + transfer.getQuantityTransferred());
        stockLevelRepository.save(stockLevel);

        // 3. Mark original replenishment request as CLOSED
        List<InventoryWarehouseRequest> requests = requestRepository.findAllByOrderByIdDesc();
        requests.stream()
                .filter(req -> req.getProductId().equals(transfer.getProductId()) && 
                               req.getLocationId().equals(transfer.getDestinationInventoryId()) &&
                               ("PENDING".equals(req.getStatus()) || "APPROVED".equals(req.getStatus()) || "FULFILLED".equals(req.getStatus())))
                .findFirst()
                .ifPresent(req -> {
                    req.setStatus("CLOSED");
                    requestRepository.save(req);
                });
    }

    @Transactional
    public void denyTransfer(Long transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer is not IN_TRANSIT");
        }

        // 1. Change status
        transfer.setStatus("DENIED");
        stockTransferRepository.save(transfer);

        // 2. Revert qty back to Main Warehouse
        warehouseInventoryService.increaseAvailableStock(transfer.getProductId(), transfer.getQuantityTransferred(), transfer.getSourceWarehouse().getId());
    }
}
