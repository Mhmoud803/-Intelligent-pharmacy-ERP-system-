package com.erp.warehouse.service;

import com.erp.inventory.exception.NotFoundException;
import com.erp.warehouse.domain.WarehouseReturn;
import com.erp.warehouse.domain.WarehouseReturnItem;
import com.erp.warehouse.dto.ReceiveWarehouseReturnRequest;
import com.erp.warehouse.dto.UpdateReturnStatusRequest;
import com.erp.warehouse.dto.WarehouseReturnDTO;
import com.erp.warehouse.enums.WarehouseReturnStatus;
import com.erp.warehouse.repo.WarehouseReturnRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseReturnService {

    private final WarehouseReturnRepository warehouseReturnRepository;
    private final WarehouseInventoryService warehouseInventoryService;
    private final com.erp.warehouse.repo.StockTransferRepository stockTransferRepository;
    private final com.erp.inventory.repository.BatchRepository batchRepository;
    private final com.erp.inventory.repository.StockLevelRepository stockLevelRepository;
    private final com.erp.inventory.repository.ProductRepository productRepository;
    private final com.erp.inventory.repository.LocationRepository locationRepository;

    @Transactional
    public WarehouseReturnDTO createReturn(ReceiveWarehouseReturnRequest request) {
        WarehouseReturn wr = new WarehouseReturn();
        wr.setTransferId(request.getTransferId());
        wr.setReturnDate(LocalDate.now());
        // Option A: Track status on the entity itself. Initial status is UNDER_INSPECTION.
        wr.setStatus(WarehouseReturnStatus.UNDER_INSPECTION);

        for (ReceiveWarehouseReturnRequest.WarehouseReturnItemRequest itemReq : request.getItems()) {
            WarehouseReturnItem item = new WarehouseReturnItem();
            item.setProductId(itemReq.getProductId());
            item.setLocationId(itemReq.getLocationId());
            item.setQuantity(itemReq.getQuantity());
            item.setWarehouseReturn(wr);
            wr.getItems().add(item);
        }

        WarehouseReturn saved = warehouseReturnRepository.save(wr);
        return mapToDTO(saved);
    }

    @Transactional
    public WarehouseReturnDTO updateReturnStatus(Long returnId, UpdateReturnStatusRequest request) {
        WarehouseReturn wr = warehouseReturnRepository.findById(returnId)
                .orElseThrow(() -> new NotFoundException("Return not found: " + returnId));

        WarehouseReturnStatus oldStatus = wr.getStatus();
        WarehouseReturnStatus newStatus = request.getStatus();

        if (oldStatus != WarehouseReturnStatus.RETURNED_TO_STOCK && newStatus == WarehouseReturnStatus.RETURNED_TO_STOCK) {
            // Only increase actual available stock when the return is approved for restock
            for (WarehouseReturnItem item : wr.getItems()) {
                warehouseInventoryService.increaseAvailableStockByLocation(
                        item.getProductId(),
                        item.getQuantity(),
                        item.getLocationId()
                );
            }
        }

        wr.setStatus(newStatus);
        WarehouseReturn saved = warehouseReturnRepository.save(wr);
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<WarehouseReturnDTO> getAllReturns() {
        return warehouseReturnRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<com.erp.warehouse.dto.StockTransferDTO> getPendingReturnedTransfers() {
        return stockTransferRepository.findByStatus("RETURNED_PENDING_INSPECTION").stream().map(transfer -> {
            String productName = productRepository.findById(transfer.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown");
            String destName = transfer.getDestinationInventoryId() != null
                ? locationRepository.findById(transfer.getDestinationInventoryId()).map(com.erp.inventory.entity.Location::getLocationName).orElse("Unknown Branch")
                : "Unknown Branch";
            return new com.erp.warehouse.dto.StockTransferDTO(
                    transfer.getId(),
                    transfer.getProductId(),
                    productName,
                    transfer.getSourceWarehouse().getId(),
                    transfer.getDestinationInventoryId(),
                    destName,
                    transfer.getQuantityTransferred(),
                    transfer.getStatus(),
                    transfer.getTransferDate()
            );
        }).collect(Collectors.toList());
    }

    private WarehouseReturnDTO mapToDTO(WarehouseReturn wr) {
        WarehouseReturnDTO dto = new WarehouseReturnDTO();
        dto.setId(wr.getId());
        dto.setTransferId(wr.getTransferId());
        dto.setReturnDate(wr.getReturnDate());
        dto.setStatus(wr.getStatus());

        List<WarehouseReturnDTO.WarehouseReturnItemDTO> itemDTOs = wr.getItems().stream().map(item -> {
            WarehouseReturnDTO.WarehouseReturnItemDTO itemDTO = new WarehouseReturnDTO.WarehouseReturnItemDTO();
            itemDTO.setId(item.getId());
            itemDTO.setProductId(item.getProductId());
            itemDTO.setLocationId(item.getLocationId());
            itemDTO.setQuantity(item.getQuantity());
            return itemDTO;
        }).collect(Collectors.toList());

        dto.setItems(itemDTOs);
        return dto;
    }

    @Transactional
    public void processReturnedTransfer(Long transferId, com.erp.warehouse.dto.WarehouseReturnProcessRequest request) {
        com.erp.warehouse.domain.StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new NotFoundException("Transfer not found"));

        if (!"RETURNED_PENDING_INSPECTION".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer is not in a valid state for return processing");
        }

        com.erp.warehouse.domain.Warehouse sourceWarehouse = transfer.getSourceWarehouse();
        if (sourceWarehouse.getLocationId() == null) {
            throw new RuntimeException("Warehouse does not have a linked Location ID");
        }

        // Fetch batches to check expiry
        List<com.erp.inventory.entity.Batch> productBatches = batchRepository.findByProductId(transfer.getProductId());
        boolean isExpired = false;
        if (productBatches != null && !productBatches.isEmpty()) {
            // Check the most recently expiring batch
            com.erp.inventory.entity.Batch firstExpiring = productBatches.stream()
                    .filter(b -> b.getExpiryDate() != null)
                    .min((b1, b2) -> b1.getExpiryDate().compareTo(b2.getExpiryDate()))
                    .orElse(null);
            
            if (firstExpiring != null && firstExpiring.getExpiryDate().isBefore(java.time.LocalDate.now())) {
                isExpired = true;
            }
        }

        String targetStockType = (isExpired || request.isManuallyDamaged()) ? "DAMAGED" : "AVAILABLE";

        // We use stockLevelRepository directly to handle DAMAGED state, or we can use the locationId.
        com.erp.inventory.entity.StockLevel stockLevel = stockLevelRepository.findByProductIdAndLocationIdAndStockType(
                transfer.getProductId(), sourceWarehouse.getLocationId(), targetStockType)
                .orElseGet(() -> {
                    com.erp.inventory.entity.StockLevel newLevel = new com.erp.inventory.entity.StockLevel();
                    // Just fetch an existing stock level to copy Product and Location references
                    com.erp.inventory.entity.StockLevel existing = stockLevelRepository.findByProductIdAndLocationId(transfer.getProductId(), sourceWarehouse.getLocationId())
                            .stream().findFirst().orElseThrow(() -> new RuntimeException("Product/Location stock level base not found"));
                    
                    newLevel.setProduct(existing.getProduct());
                    newLevel.setLocation(existing.getLocation());
                    newLevel.setOnHandQuantity(0);
                    newLevel.setMinStockLevel(0);
                    newLevel.setStockType(targetStockType);
                    return newLevel;
                });

        stockLevel.setOnHandQuantity(stockLevel.getOnHandQuantity() + transfer.getQuantityTransferred());
        stockLevelRepository.save(stockLevel);

        // Add to Batch so it can be reused
        List<com.erp.inventory.entity.Batch> locationBatches = batchRepository.findByLocationIdAndProductId(sourceWarehouse.getLocationId(), transfer.getProductId());
        com.erp.inventory.entity.Batch targetBatch;
        if (!locationBatches.isEmpty()) {
            // Prefer batch with expiry date if available
            targetBatch = locationBatches.stream()
                .filter(b -> b.getExpiryDate() != null)
                .max((b1, b2) -> b1.getExpiryDate().compareTo(b2.getExpiryDate()))
                .orElse(locationBatches.get(0));
        } else {
            targetBatch = new com.erp.inventory.entity.Batch();
            com.erp.inventory.entity.Product product = productRepository.findById(transfer.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            targetBatch.setLocation(locationRepository.findById(sourceWarehouse.getLocationId()).orElse(null));
            targetBatch.setProduct(product);
            targetBatch.setQuantity(0);
            targetBatch.setBatchNumber("RET-" + transfer.getId());
            
            if (productBatches != null && !productBatches.isEmpty()) {
                com.erp.inventory.entity.Batch latestBatch = productBatches.stream()
                    .filter(b -> b.getExpiryDate() != null)
                    .max((b1, b2) -> b1.getExpiryDate().compareTo(b2.getExpiryDate()))
                    .orElse(null);
                if (latestBatch != null) {
                    targetBatch.setExpiryDate(latestBatch.getExpiryDate());
                } else {
                    targetBatch.setExpiryDate(java.time.LocalDate.now().plusYears(1));
                }
            } else {
                targetBatch.setExpiryDate(java.time.LocalDate.now().plusYears(1));
            }
        }
        
        targetBatch.setQuantity(targetBatch.getQuantity() + transfer.getQuantityTransferred());
        batchRepository.save(targetBatch);

        transfer.setStatus("RETURN_PROCESSED");
        stockTransferRepository.save(transfer);
    }
}
