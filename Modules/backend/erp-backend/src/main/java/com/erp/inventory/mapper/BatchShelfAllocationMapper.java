package com.erp.inventory.mapper;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.entity.BatchShelfAllocation;
import org.springframework.stereotype.Component;

@Component
public class BatchShelfAllocationMapper {

    public BatchShelfAllocationDto toDto(BatchShelfAllocation entity) {
        if (entity == null) return null;
        return new BatchShelfAllocationDto(
                entity.getId(),
                entity.getBatch().getId(),
                entity.getBatch().getBatchNumber(),
                entity.getShelf().getId(),
                entity.getShelf().getLocation().getId(),
                entity.getShelf().getLocation().getLocationName(),
                entity.getQuantity(),
                entity.getThreshold()
        );
    }
}
