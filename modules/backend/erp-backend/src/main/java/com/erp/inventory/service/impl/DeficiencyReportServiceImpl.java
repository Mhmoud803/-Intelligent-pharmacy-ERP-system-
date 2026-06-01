package com.erp.inventory.service.impl;

import com.erp.inventory.dto.DeficiencyReportDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.NearExpiryBatchDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.service.DeficiencyReportService;
import com.erp.inventory.service.LowStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeficiencyReportServiceImpl implements DeficiencyReportService {

    private final LowStockService lowStockService;
    private final BatchRepository batchRepository;

    public DeficiencyReportServiceImpl(LowStockService lowStockService,
                                       BatchRepository batchRepository) {
        this.lowStockService = lowStockService;
        this.batchRepository = batchRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DeficiencyReportDto generateReport(java.util.UUID locationId, int nearExpiryDays) {
        List<LowStockProductDto> lowStock;
        try {
            lowStock = lowStockService.getLowStockProducts(null, null, locationId);
        } catch (Exception e) {
            lowStock = List.of();
        }
        LocalDate today = LocalDate.now();
        LocalDate until = today.plusDays(nearExpiryDays);
        List<Batch> nearExpiryBatches = batchRepository.findByLocationIdAndExpiryDateBetween(locationId, today, until);
        List<NearExpiryBatchDto> nearExpiry = nearExpiryBatches.stream()
                .map(b -> new NearExpiryBatchDto(
                        b.getId(),
                        b.getProduct().getId(),
                        b.getProduct().getName(),
                        b.getBatchNumber(),
                        b.getExpiryDate()))
                .collect(Collectors.toList());
        return new DeficiencyReportDto(lowStock, nearExpiry, Instant.now());
    }
}
