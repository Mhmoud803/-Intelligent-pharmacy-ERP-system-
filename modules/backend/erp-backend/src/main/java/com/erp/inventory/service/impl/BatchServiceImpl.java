package com.erp.inventory.service.impl;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.BatchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static com.erp.inventory.service.BatchSpecifications.*;

@Service
@Transactional
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final BatchMapper batchMapper;

    public BatchServiceImpl(BatchRepository batchRepository,
                            ProductRepository productRepository,
                            LocationRepository locationRepository,
                            BatchMapper batchMapper) {
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.batchMapper = batchMapper;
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
        return batchMapper.toDto(batchRepository.save(batch));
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
        return batchMapper.toDto(batch);
    }

    @Override
    public BatchDto clearBatch(Integer batchId, BatchClearanceRequest request) {
        Batch batch = findBatch(batchId);
        if (request.quantityToDeduct() > batch.getQuantity()) {
            throw new IllegalArgumentException("Quantity to deduct cannot exceed batch quantity");
        }
        batch.setClearanceDate(java.time.LocalDate.now());
        batch.setClearanceReason(request.reason());
        batch.setQuantity(batch.getQuantity() - request.quantityToDeduct());
        return batchMapper.toDto(batchRepository.save(batch));
    }

    @Override
    public void delete(Integer batchId) {
        batchRepository.delete(findBatch(batchId));
    }

    private Batch findBatch(Integer batchId) {
        return batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found: " + batchId));
    }
}
