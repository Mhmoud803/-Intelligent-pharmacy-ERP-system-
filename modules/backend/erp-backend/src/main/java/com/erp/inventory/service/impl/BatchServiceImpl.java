package com.erp.inventory.service.impl;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.BatchTransactionLog;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.BatchTransactionLogRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.BatchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static com.erp.inventory.service.BatchSpecifications.*;

@Service
@Transactional
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final BatchTransactionLogRepository batchTransactionLogRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final BatchMapper batchMapper;

    public BatchServiceImpl(BatchRepository batchRepository,
                            BatchTransactionLogRepository batchTransactionLogRepository,
                            ProductRepository productRepository,
                            LocationRepository locationRepository,
                            BatchMapper batchMapper) {
        this.batchRepository = batchRepository;
        this.batchTransactionLogRepository = batchTransactionLogRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.batchMapper = batchMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchDto> getAvailableBatchesFefo(Integer productId, Integer locationId) {
        List<Batch> batches = batchRepository.findAvailableByProductAndLocationOrderByExpiryAsc(
                productId, locationId, LocalDate.now());
        return batches.stream().map(batchMapper::toDto).toList();
    }

    @Override
    public void validateBatchAvailableForSale(Integer batchId) {
        Batch batch = findBatch(batchId);
        if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot sell from expired batch (id=" + batchId + ", expiry=" + batch.getExpiryDate() + ")");
        }
        if (batch.getStockType() == StockType.EXPIRED) {
            throw new IllegalStateException("Cannot sell from batch with status EXPIRED (id=" + batchId + ")");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BatchDto> searchBatches(Integer productId, Integer locationId, StockType stockType,
                                       LocalDate expiryBefore, String batchNumber, Pageable pageable) {
        Specification<Batch> spec = Specification.where(hasProductId(productId))
                .and(hasLocationId(locationId))
                .and(hasStockType(stockType))
                .and(expiryBefore(expiryBefore))
                .and(batchNumberContains(batchNumber));
        return batchRepository.findAll(spec, pageable).map(batchMapper::toDto);
    }

    @Override
    public BatchDto create(UpsertBatchRequest request) {
        if (request.expiryDate() == null) {
            throw new IllegalArgumentException("Batch must have an expiry date");
        }
        if (request.quantity() == null || request.quantity() < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative");
        }
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found: " + request.productId()));
        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new NotFoundException("Location not found: " + request.locationId()));
        Batch batch = new Batch();
        batch.setProduct(product);
        batch.setLocation(location);
        batch.setStockType(request.stockType() != null ? request.stockType() : StockType.AVAILABLE);
        batch.setQuantity(request.quantity());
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
        BatchTransactionLog log = new BatchTransactionLog();
        log.setBatchId(saved.getId());
        log.setOperationType("CREATE");
        log.setQuantityBefore(null);
        log.setQuantityAfter(saved.getQuantity());
        log.setQuantityDelta(saved.getQuantity());
        log.setUserIdentifier(currentUserIdentifier());
        batchTransactionLogRepository.save(log);
        return batchMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BatchDto getBatch(Integer batchId) {
        return batchMapper.toDto(findBatch(batchId));
    }

    @Override
    public BatchDto update(Integer batchId, UpsertBatchRequest request) {
        if (request.quantity() != null && request.quantity() < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative");
        }
        Batch batch = findBatch(batchId);
        Integer qtyBefore = batch.getQuantity();
        if (request.productId() != null && !request.productId().equals(batch.getProduct().getId())) {
            Integer pid = request.productId();
            Product p = productRepository.findById(pid)
                    .orElseThrow(() -> new NotFoundException("Product not found: " + pid));
            batch.setProduct(p);
        }
        if (request.locationId() != null && !request.locationId().equals(batch.getLocation().getId())) {
            Integer lid = request.locationId();
            Location loc = locationRepository.findById(lid)
                    .orElseThrow(() -> new NotFoundException("Location not found: " + lid));
            batch.setLocation(loc);
        }
        if (request.stockType() != null) batch.setStockType(request.stockType());
        if (request.quantity() != null) batch.setQuantity(request.quantity());
        if (request.batchNumber() != null) batch.setBatchNumber(request.batchNumber());
        if (request.cost() != null) batch.setCost(request.cost());
        if (request.supplierId() != null) batch.setSupplierId(request.supplierId());
        if (request.manufacturingDate() != null) batch.setManufacturingDate(request.manufacturingDate());
        if (request.expiryDate() != null) batch.setExpiryDate(request.expiryDate());
        if (request.receivingDate() != null) batch.setReceivingDate(request.receivingDate());
        if (request.alertDate() != null) batch.setAlertDate(request.alertDate());
        if (request.clearanceDate() != null) batch.setClearanceDate(request.clearanceDate());
        if (request.parentBatchId() != null) {
            Integer parentId = request.parentBatchId();
            Batch parent = batchRepository.findById(parentId)
                    .orElseThrow(() -> new NotFoundException("Parent batch not found: " + parentId));
            batch.setParentBatch(parent);
        } else if (request.parentBatchId() == null && batch.getParentBatch() != null) {
            batch.setParentBatch(null);
        }
        Batch saved = batchRepository.save(batch);
        BatchTransactionLog log = new BatchTransactionLog();
        log.setBatchId(saved.getId());
        log.setOperationType("UPDATE");
        log.setQuantityBefore(qtyBefore);
        log.setQuantityAfter(saved.getQuantity());
        log.setQuantityDelta(saved.getQuantity() != null && qtyBefore != null ? saved.getQuantity() - qtyBefore : null);
        log.setUserIdentifier(currentUserIdentifier());
        batchTransactionLogRepository.save(log);
        return batchMapper.toDto(saved);
    }

    @Override
    public BatchDto clearBatch(Integer batchId, BatchClearanceRequest request) {
        Batch batch = findBatch(batchId);
        if (request.quantityToDeduct() > batch.getQuantity()) {
            throw new IllegalArgumentException("Quantity to deduct cannot exceed batch quantity");
        }
        int qtyBefore = batch.getQuantity();
        int deduct = request.quantityToDeduct();
        long financialLossCents = (batch.getCost() != null ? batch.getCost() : 0) * (long) deduct;
        batch.setClearanceDate(LocalDate.now());
        batch.setClearanceReason(request.reason());
        batch.setQuantity(qtyBefore - deduct);
        Batch saved = batchRepository.save(batch);
        BatchTransactionLog log = new BatchTransactionLog();
        log.setBatchId(saved.getId());
        log.setOperationType("CLEAR");
        log.setQuantityBefore(qtyBefore);
        log.setQuantityAfter(saved.getQuantity());
        log.setQuantityDelta(-deduct);
        log.setFinancialLossCents(financialLossCents);
        log.setUserIdentifier(currentUserIdentifier());
        batchTransactionLogRepository.save(log);
        return batchMapper.toDto(saved);
    }

    @Override
    public void delete(Integer batchId) {
        Batch batch = findBatch(batchId);
        BatchTransactionLog log = new BatchTransactionLog();
        log.setBatchId(batch.getId());
        log.setOperationType("DELETE");
        log.setQuantityBefore(batch.getQuantity());
        log.setQuantityAfter(null);
        log.setQuantityDelta(batch.getQuantity() != null ? -batch.getQuantity() : null);
        log.setUserIdentifier(currentUserIdentifier());
        batchTransactionLogRepository.save(log);
        batchRepository.delete(batch);
    }

    private Batch findBatch(Integer batchId) {
        return batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found: " + batchId));
    }

    private static String currentUserIdentifier() {
        try {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                return auth.getName();
            }
        } catch (Exception ignored) { }
        return "system";
    }
}
