package com.erp.inventory.service;

import com.erp.inventory.dto.IncomingTransferDTO;
import com.erp.inventory.entity.IncomingStockTransfer;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.repository.IncomingTransferRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.repository.BatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service("inventoryGoodsReceiptService")
@RequiredArgsConstructor
public class GoodsReceiptService {

    private final IncomingTransferRepository transferRepository;
    private final ProductRepository productRepository;
    private final StockLevelRepository stockLevelRepository;
    private final LocationRepository locationRepository;
    private final BatchRepository batchRepository;

    @Transactional(readOnly = true)
    public List<IncomingTransferDTO> getIncomingTransfers(UUID locationId) {
        return transferRepository.findByDestinationLocationIdAndStatus(locationId, "IN_TRANSIT")
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void acceptTransfer(Long transferId) {
        IncomingStockTransfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer is not in transit");
        }

        transfer.setStatus("RECEIVED");
        transferRepository.save(transfer);

        // Add stock to destination location
        StockLevel stockLevel = stockLevelRepository.findByProductIdAndLocationId(
                transfer.getProductId(), transfer.getDestinationLocationId())
                .orElseGet(() -> {
                    StockLevel newLevel = new StockLevel();
                    newLevel.setProduct(productRepository.getReferenceById(transfer.getProductId()));
                    newLevel.setLocation(locationRepository.getReferenceById(transfer.getDestinationLocationId()));
                    newLevel.setOnHandQuantity(0);
                    newLevel.setMinStockLevel(0);
                    newLevel.setStockType("AVAILABLE");
                    return newLevel;
                });

        stockLevel.setOnHandQuantity(stockLevel.getOnHandQuantity() + transfer.getQuantityTransferred());
        stockLevelRepository.save(stockLevel);

        // Auto-sync Batch
        List<Batch> existingBatches = batchRepository.findByLocationIdAndProductId(transfer.getDestinationLocationId(), transfer.getProductId());
        if (existingBatches == null || existingBatches.isEmpty()) {
            Batch newBatch = new Batch();
            newBatch.setProduct(stockLevel.getProduct());
            newBatch.setLocation(locationRepository.getReferenceById(transfer.getDestinationLocationId()));
            newBatch.setBatchNumber("TR-" + transfer.getId());
            newBatch.setReceivingDate(LocalDate.now());
            newBatch.setExpiryDate(LocalDate.now().plusYears(1));
            newBatch.setQuantity(transfer.getQuantityTransferred());
            newBatch.setCost(0);
            batchRepository.save(newBatch);
        } else {
            // If batch exists, you might want to update its quantity
            Batch existingBatch = existingBatches.get(0);
            existingBatch.setQuantity(existingBatch.getQuantity() + transfer.getQuantityTransferred());
            batchRepository.save(existingBatch);
        }
    }

    @Transactional
    public void denyTransfer(Long transferId) {
        IncomingStockTransfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer is not in transit");
        }

        // Change status to RETURNED_PENDING_INSPECTION so warehouse can process it
        transfer.setStatus("RETURNED_PENDING_INSPECTION");
        transferRepository.save(transfer);
    }

    private IncomingTransferDTO mapToDto(IncomingStockTransfer transfer) {
        String productName = productRepository.findById(transfer.getProductId())
                .map(Product::getName)
                .orElse("Unknown");

        return new IncomingTransferDTO(
                transfer.getId(),
                transfer.getProductId(),
                productName,
                transfer.getSourceWarehouseId(),
                transfer.getDestinationLocationId(),
                transfer.getQuantityTransferred(),
                transfer.getStatus(),
                transfer.getTransferDate()
        );
    }
}
