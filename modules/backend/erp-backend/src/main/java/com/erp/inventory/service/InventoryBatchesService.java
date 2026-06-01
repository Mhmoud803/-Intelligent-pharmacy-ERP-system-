package com.erp.inventory.service;

import com.erp.inventory.dto.InventoryBatchDTO;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.repository.BatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryBatchesService {

    private final BatchRepository batchRepository;

    @Transactional(readOnly = true)
    public List<InventoryBatchDTO> getActiveBatchesByLocation(UUID locationId) {
        List<Batch> batches = batchRepository.findByLocationIdAndQuantityGreaterThanZero(locationId);
        
        return batches.stream().map(batch -> {
            InventoryBatchDTO dto = new InventoryBatchDTO();
            dto.setId(batch.getId());
            dto.setBatchNumber(batch.getBatchNumber());
            dto.setProductName(batch.getProduct().getName());
            dto.setQuantity(batch.getQuantity());
            dto.setExpiryDate(batch.getExpiryDate());
            dto.setSupplierId(batch.getSupplierId());
            return dto;
        }).collect(Collectors.toList());
    }
}
