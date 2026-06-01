package com.erp.inventory.service;

import com.erp.inventory.dto.MissingProductLogDto;
import com.erp.inventory.dto.MissingProductRequestDto;
import com.erp.inventory.entity.MissingProductLog;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.MissingProductLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;

@Service
public class MissingProductService {

    private final MissingProductLogRepository repository;
    private final InventoryAlertService inventoryAlertService;
    private final StockLevelService stockLevelService;

    public MissingProductService(MissingProductLogRepository repository,
                                 InventoryAlertService inventoryAlertService,
                                 StockLevelService stockLevelService) {
        this.repository = repository;
        this.inventoryAlertService = inventoryAlertService;
        this.stockLevelService = stockLevelService;
    }

    @Transactional
    public MissingProductLogDto logMissingProduct(MissingProductRequestDto request) {
        MissingProductLog log = new MissingProductLog();
        log.setRequestedName(request.requestedName());
        log.setRequestedQty(request.requestedQty() != null ? request.requestedQty() : 1);
        log.setLocationId(request.locationId());
        
        log = repository.save(log);
        return toDto(log);
    }

    @Transactional(readOnly = true)
    public List<MissingProductLogDto> getPendingMissingProducts(UUID locationId) {
        return repository.findByLocationIdAndStatusOrderByCreatedAtDesc(locationId, "PENDING")
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public MissingProductLogDto resolveMissingProduct(Integer id, UUID productId, UUID defaultLocationId) {
        MissingProductLog log = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Missing product log not found with ID: " + id));
        
        // Initialize stock to 0 using proper service
        if (productId != null) {
            com.erp.inventory.dto.UpsertStockLevelRequest stockReq = new com.erp.inventory.dto.UpsertStockLevelRequest(
                productId,
                defaultLocationId,
                "AVAILABLE",
                0,
                "STANDARD"
            );
            stockLevelService.create(stockReq);
            
            // Instantly alert the procurement team
            inventoryAlertService.createUrgentPosAlert(defaultLocationId, productId, log.getRequestedQty());
        }

        log.setStatus("RESOLVED");
        log = repository.save(log);
        return toDto(log);
    }

    private MissingProductLogDto toDto(MissingProductLog log) {
        return new MissingProductLogDto(
                log.getId(),
                log.getRequestedName(),
                log.getRequestedQty(),
                log.getStatus(),
                log.getCreatedAt()
        );
    }
}
