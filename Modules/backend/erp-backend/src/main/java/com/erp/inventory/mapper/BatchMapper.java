package com.erp.inventory.mapper;

import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.entity.Batch;
import org.springframework.stereotype.Component;

@Component
public class BatchMapper {

    public BatchDto toDto(Batch entity) {
        if (entity == null) return null;
        Integer parentBatchId = entity.getParentBatch() != null ? entity.getParentBatch().getId() : null;
        return new BatchDto(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getProduct().getName(),
                entity.getLocation().getId(),
                entity.getLocation().getLocationName(),
                entity.getStockType(),
                entity.getQuantity(),
                entity.getBatchNumber(),
                entity.getCost(),
                entity.getSupplierId(),
                entity.getManufacturingDate(),
                entity.getExpiryDate(),
                entity.getReceivingDate(),
                entity.getAlertDate(),
                entity.getClearanceDate(),
                entity.getClearanceReason(),
                parentBatchId
        );
    }
}
