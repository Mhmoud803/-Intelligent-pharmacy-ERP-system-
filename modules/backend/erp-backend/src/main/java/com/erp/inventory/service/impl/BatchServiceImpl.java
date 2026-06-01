package com.erp.inventory.service.impl;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.BatchTransactionLog;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.BatchTransactionLogRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.BatchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final BatchTransactionLogRepository batchTransactionLogRepository;
    private final ProductRepository productRepository;
    private final BatchMapper batchMapper;

    public BatchServiceImpl(BatchRepository batchRepository,
                            BatchTransactionLogRepository batchTransactionLogRepository,
                            ProductRepository productRepository,
                            BatchMapper batchMapper) {
        this.batchRepository = batchRepository;
        this.batchTransactionLogRepository = batchTransactionLogRepository;
        this.productRepository = productRepository;
        this.batchMapper = batchMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchDto> getAvailableBatchesFefo(UUID productId, UUID locationId) {
        // Master Data only. FEFO is handled by PharmacyInventory / WarehouseStock directly now.
        return List.of();
    }

    @Override
    public void validateBatchAvailableForSale(UUID batchId) {
        Batch batch = findBatch(batchId);
        if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot sell from expired batch (id=" + batchId + ", expiry=" + batch.getExpiryDate() + ")");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BatchDto> searchBatches(UUID productId, UUID locationId, StockType stockType,
                                       LocalDate expiryBefore, String batchNumber, Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<Batch> spec = org.springframework.data.jpa.domain.Specification.where(com.erp.inventory.service.BatchSpecifications.hasLocationId(locationId))
                .and(com.erp.inventory.service.BatchSpecifications.hasProductId(productId))
                .and(com.erp.inventory.service.BatchSpecifications.hasStockType(stockType))
                .and(com.erp.inventory.service.BatchSpecifications.expiryBefore(expiryBefore))
                .and(com.erp.inventory.service.BatchSpecifications.batchNumberContains(batchNumber));
        return batchRepository.findAll(spec, pageable).map(batchMapper::toDto);
    }

    @Override
    public BatchDto create(UpsertBatchRequest request) {
        if (request.expiryDate() == null) {
            throw new IllegalArgumentException("Batch must have an expiry date");
        }
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found: " + request.productId()));
                
        Batch batch = new Batch();
        batch.setProduct(product);
        batch.setBatchNumber(request.batchNumber());
        batch.setCost(request.cost());
        batch.setSupplierId(request.supplierId());
        batch.setManufacturingDate(request.manufacturingDate());
        batch.setExpiryDate(request.expiryDate());
        batch.setReceivingDate(request.receivingDate());
        batch.setAlertDate(request.alertDate());
        batch.setClearanceDate(request.clearanceDate());
        if (request.parentBatchId() != null) {
            Batch parent = batchRepository.findById(request.parentBatchId())
                    .orElseThrow(() -> new NotFoundException("Parent batch not found: " + request.parentBatchId()));
            batch.setParentBatch(parent);
        }
        Batch saved = batchRepository.save(batch);
        return batchMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BatchDto getBatch(UUID batchId) {
        return batchMapper.toDto(findBatch(batchId));
    }

    @Override
    public BatchDto update(UUID batchId, UpsertBatchRequest request) {
        Batch batch = findBatch(batchId);
        if (request.productId() != null && !request.productId().equals(batch.getProduct().getId())) {
            UUID pid = request.productId();
            Product p = productRepository.findById(pid)
                    .orElseThrow(() -> new NotFoundException("Product not found: " + pid));
            batch.setProduct(p);
        }
        if (request.batchNumber() != null) batch.setBatchNumber(request.batchNumber());
        if (request.cost() != null) batch.setCost(request.cost());
        if (request.supplierId() != null) batch.setSupplierId(request.supplierId());
        if (request.manufacturingDate() != null) batch.setManufacturingDate(request.manufacturingDate());
        if (request.expiryDate() != null) batch.setExpiryDate(request.expiryDate());
        if (request.receivingDate() != null) batch.setReceivingDate(request.receivingDate());
        if (request.alertDate() != null) batch.setAlertDate(request.alertDate());
        if (request.clearanceDate() != null) batch.setClearanceDate(request.clearanceDate());
        
        Batch saved = batchRepository.save(batch);
        return batchMapper.toDto(saved);
    }

    @Override
    public BatchDto clearBatch(UUID batchId, BatchClearanceRequest request) {
        Batch batch = findBatch(batchId);
        batch.setClearanceDate(LocalDate.now());
        batch.setClearanceReason(request.reason());
        Batch saved = batchRepository.save(batch);
        return batchMapper.toDto(saved);
    }

    @Override
    public void delete(UUID batchId) {
        Batch batch = findBatch(batchId);
        batchRepository.delete(batch);
    }

    private Batch findBatch(UUID batchId) {
        return batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found: " + batchId));
    }

    private static String currentUserIdentifier() {
        return "system";
    }
}
