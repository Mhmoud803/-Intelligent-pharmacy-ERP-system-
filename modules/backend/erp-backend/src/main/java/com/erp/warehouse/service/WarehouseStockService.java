package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.repository.BatchRepository;
import com.erp.warehouse.dto.WarehouseBatchDto;
import com.erp.warehouse.dto.WarehouseProductSumDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class WarehouseStockService {

    private final BatchRepository batchRepository;

    public WarehouseStockService(BatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    public List<WarehouseBatchDto> getBatchesByLocation(UUID locationId) {
        return batchRepository.findByLocationIdAndQuantityGreaterThanZero(locationId).stream()
                .map(this::toBatchDto)
                .toList();
    }

    public List<WarehouseProductSumDto> getProductSumsByLocation(UUID locationId) {
        return batchRepository.aggregateValidStockByLocation(locationId).stream()
                .map(row -> new WarehouseProductSumDto(
                        (UUID) row[0],
                        (String) row[1],
                        (String) row[2],
                        ((Number) row[3]).intValue()))
                .toList();
    }

    private WarehouseBatchDto toBatchDto(Batch batch) {
        return new WarehouseBatchDto(
                batch.getId(),
                batch.getProduct().getId(),
                batch.getProduct().getName(),
                batch.getBatchNumber(),
                batch.getQuantity(),
                batch.getExpiryDate());
    }
}
