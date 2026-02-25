package com.erp.warehouse.service;

import com.erp.inventory.exception.NotFoundException;
import com.erp.shared.entity.User;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.InspectionRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class InspectionService {

    private final InspectionRecordRepository inspectionRepository;
    private final GoodsReceiptRepository goodsReceiptRepository;
    private final WarehouseInventoryService inventoryService;
    private final EntityManager entityManager;

    public InspectionService(InspectionRecordRepository inspectionRepository,
                             GoodsReceiptRepository goodsReceiptRepository,
                             WarehouseInventoryService inventoryService,
                             EntityManager entityManager) {
        this.inspectionRepository = inspectionRepository;
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.inventoryService = inventoryService;
        this.entityManager = entityManager;
    }

    /**
     * Inspect a BLOCKED goods receipt. The entire receipt is either released or rejected
     * atomically — partial inspection is not supported at this stage.
     *
     * @param receiptId   the goods receipt to inspect
     * @param decision    PASSED or FAILED
     * @param inspectedById user performing the inspection (nullable)
     * @param notes       free-text inspection notes (nullable)
     * @return the created InspectionRecord
     */
    public InspectionRecord inspectReceipt(Long receiptId,
                                           InspectionStatus decision,
                                           Long inspectedById,
                                           String notes) {
        if (decision == InspectionStatus.PENDING) {
            throw new IllegalArgumentException("Inspection decision must be PASSED or FAILED");
        }

        GoodsReceipt receipt = goodsReceiptRepository.findById(receiptId)
                .orElseThrow(() -> new NotFoundException("Goods receipt not found: " + receiptId));

        if (receipt.getStatus() != GoodsReceiptStatus.BLOCKED) {
            throw new InvalidReceiptStateException(
                    "Receipt " + receiptId + " is " + receipt.getStatus()
                            + "; only BLOCKED receipts can be inspected");
        }

        Long warehouseId = receipt.getWarehouse().getId();

        InspectionRecord record = new InspectionRecord();
        record.setGoodsReceipt(receipt);
        record.setStatus(decision);
        record.setInspectedAt(LocalDateTime.now());
        record.setNotes(notes);

        if (inspectedById != null) {
            User inspector = entityManager.find(User.class, inspectedById);
            record.setInspectedBy(inspector);
        }

        if (decision == InspectionStatus.PASSED) {
            for (GoodsReceiptLine line : receipt.getLines()) {
                inventoryService.releaseBlockedStock(
                        line.getProduct().getId(),
                        line.getQtyReceived(),
                        warehouseId);
            }
            receipt.setStatus(GoodsReceiptStatus.RELEASED);
        } else {
            for (GoodsReceiptLine line : receipt.getLines()) {
                inventoryService.removeBlockedStock(
                        line.getProduct().getId(),
                        line.getQtyReceived(),
                        warehouseId);
            }
            receipt.setStatus(GoodsReceiptStatus.REJECTED);
        }

        goodsReceiptRepository.save(receipt);
        receipt.getInspections().add(record);
        return inspectionRepository.save(record);
    }

    @Transactional(readOnly = true)
    public List<InspectionRecord> getByReceipt(Long receiptId) {
        return inspectionRepository.findByGoodsReceiptId(receiptId);
    }

    @Transactional(readOnly = true)
    public List<InspectionRecord> getByStatus(InspectionStatus status) {
        return inspectionRepository.findByStatus(status);
    }
}
