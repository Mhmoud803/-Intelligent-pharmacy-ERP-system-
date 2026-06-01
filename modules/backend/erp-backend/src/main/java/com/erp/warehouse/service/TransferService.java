package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.TransferItem;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.exception.InsufficientStockException;
import com.erp.warehouse.exception.InvalidTransferStateException;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.WarehouseRepository;
import com.erp.warehouse.repo.WarehouseTransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TransferService {

    private final WarehouseTransferRepository transferRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final WarehouseInventoryService inventoryService;
    private final MovementService movementService;
    private final WholeBatchDispatchService wholeBatchDispatchService;

    public TransferService(WarehouseTransferRepository transferRepository,
                           WarehouseRepository warehouseRepository,
                           ProductRepository productRepository,
                           WarehouseInventoryService inventoryService,
                           MovementService movementService,
                           WholeBatchDispatchService wholeBatchDispatchService) {
        this.transferRepository = transferRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
        this.movementService = movementService;
        this.wholeBatchDispatchService = wholeBatchDispatchService;
    }

    /**
     * Create a transfer request between two warehouses.
     * Validates both warehouses exist and that the source has sufficient AVAILABLE
     * stock for every requested item. Status is set to PENDING.
     */
    public WarehouseTransfer createTransfer(Long sourceWarehouseId,
                                            Long destinationWarehouseId,
                                            List<TransferItemInput> items) {
        if (sourceWarehouseId.equals(destinationWarehouseId)) {
            throw new IllegalArgumentException("Source and destination warehouses must differ");
        }

        Warehouse source = warehouseRepository.findById(sourceWarehouseId)
                .orElseThrow(() -> new WarehouseNotFoundException(
                        "Source warehouse not found: " + sourceWarehouseId));
        Warehouse destination = warehouseRepository.findById(destinationWarehouseId)
                .orElseThrow(() -> new WarehouseNotFoundException(
                        "Destination warehouse not found: " + destinationWarehouseId));

        int totalQty = 0;
        for (TransferItemInput item : items) {
            int available = inventoryService.getAvailableStock(item.productId(), sourceWarehouseId);
            if (available < item.quantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product " + item.productId()
                                + " at warehouse " + sourceWarehouseId
                                + ": required " + item.quantity() + ", available " + available);
            }
            totalQty += item.quantity();
        }

        WarehouseTransfer transfer = new WarehouseTransfer();
        transfer.setSourceWarehouse(source);
        transfer.setDestinationWarehouse(destination);
        transfer.setTransferDate(LocalDate.now());
        transfer.setTotalQuantity(totalQty);
        transfer.setStatus(TransferStatus.PENDING);

        for (TransferItemInput item : items) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException(
                            "Product not found: " + item.productId()));

            TransferItem ti = new TransferItem();
            ti.setWarehouseTransfer(transfer);
            ti.setProduct(product);
            ti.setBatchNumber(item.batchNumber());
            ti.setQuantity(item.quantity());
            ti.setRequestedQuantity(item.quantity());
            transfer.getItems().add(ti);
        }

        return transferRepository.save(transfer);
    }

    /**
     * Dispatch a PENDING transfer — transitions to IN_TRANSIT.
     * Decreases AVAILABLE stock at the source warehouse and records outbound movements.
     */
    public WarehouseTransfer dispatchTransfer(Long transferId) {
        WarehouseTransfer transfer = findTransfer(transferId);
        assertStatus(transfer, TransferStatus.PENDING, "dispatched");

        Long sourceId = transfer.getSourceWarehouse().getId();
        Long destId = transfer.getDestinationWarehouse().getId();
        UUID sourceLocationId = inventoryService.resolveLocationId(sourceId);
        UUID destLocationId = inventoryService.resolveLocationId(destId);

        int totalDispatched = 0;
        for (TransferItem item : transfer.getItems()) {
            UUID productId = item.getProduct().getId();
            int requested = item.getRequestedQuantity() != null
                    ? item.getRequestedQuantity()
                    : item.getQuantity();

            WholeBatchDispatchService.WholeBatchDispatchResult result =
                    wholeBatchDispatchService.dispatchWholeBatchesFefo(
                            productId, sourceLocationId, destLocationId, requested);

            item.setDispatchedQuantity(result.dispatchedQuantity());
            item.setQuantity(result.dispatchedQuantity());
            if (!result.batchNumbers().isEmpty()) {
                item.setBatchNumber(String.join(", ", result.batchNumbers()));
            }
            totalDispatched += result.dispatchedQuantity();

            movementService.recordMovement(
                    sourceId, destId, productId, result.dispatchedQuantity());
        }

        transfer.setTotalQuantity(totalDispatched);
        transfer.setStatus(TransferStatus.IN_TRANSIT);
        return transferRepository.save(transfer);
    }

    /**
     * Receive an IN_TRANSIT transfer — transitions to COMPLETED.
     * Increases AVAILABLE stock at the destination warehouse.
     */
    public WarehouseTransfer receiveTransfer(Long transferId) {
        WarehouseTransfer transfer = findTransfer(transferId);
        assertStatus(transfer, TransferStatus.IN_TRANSIT, "received");

        Long destId = transfer.getDestinationWarehouse().getId();
        UUID destLocationId = inventoryService.resolveLocationId(destId);
        for (TransferItem item : transfer.getItems()) {
            wholeBatchDispatchService.syncAvailableStockFromBatches(
                    item.getProduct().getId(), destLocationId);
            UUID sourceLocationId = inventoryService.resolveLocationId(
                    transfer.getSourceWarehouse().getId());
            wholeBatchDispatchService.syncAvailableStockFromBatches(
                    item.getProduct().getId(), sourceLocationId);
        }

        transfer.setStatus(TransferStatus.COMPLETED);
        return transferRepository.save(transfer);
    }

    /**
     * Cancel a PENDING transfer (cannot cancel once dispatched).
     */
    public WarehouseTransfer cancelTransfer(Long transferId) {
        WarehouseTransfer transfer = findTransfer(transferId);
        assertStatus(transfer, TransferStatus.PENDING, "cancelled");
        transfer.setStatus(TransferStatus.CANCELLED);
        return transferRepository.save(transfer);
    }

    @Transactional(readOnly = true)
    public WarehouseTransfer getById(Long id) {
        return findTransfer(id);
    }

    @Transactional(readOnly = true)
    public List<WarehouseTransfer> getByStatus(TransferStatus status) {
        return transferRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<WarehouseTransfer> getAll() {
        return transferRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<WarehouseTransfer> getBySourceWarehouse(Long warehouseId) {
        return transferRepository.findBySourceWarehouseId(warehouseId);
    }

    @Transactional(readOnly = true)
    public List<WarehouseTransfer> getByDestinationWarehouse(Long warehouseId) {
        return transferRepository.findByDestinationWarehouseId(warehouseId);
    }

    private WarehouseTransfer findTransfer(Long id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Transfer not found: " + id));
    }

    private void assertStatus(WarehouseTransfer transfer,
                              TransferStatus expected,
                              String action) {
        if (transfer.getStatus() != expected) {
            throw new InvalidTransferStateException(
                    "Transfer " + transfer.getId() + " is " + transfer.getStatus()
                            + "; only " + expected + " transfers can be " + action);
        }
    }

    /**
     * Input record for transfer line items.
     */
    public record TransferItemInput(
            UUID productId,
            Integer quantity,
            String batchNumber
    ) {}
}
