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

        // Under the Whole-Batch Transfer architecture, the dispatch process
        // (WholeBatchDispatchService) has already updated the Batch's locationId
        // to the destination location. The receiving action is merely a status acknowledgement.
        transfer.setStatus("RECEIVED");
        transferRepository.save(transfer);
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
