package com.erp.inventory.service.impl;

import com.erp.inventory.dto.InventoryAlertDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.InventoryAlert;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.InventoryAlertRepository;
import com.erp.inventory.service.InventoryAlertService;
import com.erp.inventory.service.LowStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;

@Service
public class InventoryAlertServiceImpl implements InventoryAlertService {

    private final InventoryAlertRepository alertRepository;
    private final LowStockService lowStockService;
    private final BatchRepository batchRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    public InventoryAlertServiceImpl(InventoryAlertRepository alertRepository,
                                     LowStockService lowStockService,
                                     BatchRepository batchRepository,
                                     org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.alertRepository = alertRepository;
        this.lowStockService = lowStockService;
        this.batchRepository = batchRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryAlertDto> getAlerts(UUID locationId, Boolean unreadOnly) {
        List<InventoryAlert> list = Boolean.TRUE.equals(unreadOnly)
                ? alertRepository.findByLocationIdAndReadFlagFalseOrderByCreatedAtDesc(locationId)
                : alertRepository.findByLocationIdOrderByCreatedAtDesc(locationId, org.springframework.data.domain.PageRequest.of(0, 500));
        return list.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void refreshAlerts(UUID locationId, int nearExpiryDays) {
        // Technically this deletes ALL alerts globally! For tenant isolation we should only delete the tenant's alerts.
        // Wait, alertRepository.deleteAll() deletes everything. We should fix this.
        alertRepository.deleteAll(alertRepository.findByLocationIdOrderByCreatedAtDesc(locationId, org.springframework.data.domain.Pageable.unpaged()));
        try {
            List<LowStockProductDto> lowStock = lowStockService.getLowStockProducts(null, null, locationId);
            for (LowStockProductDto p : lowStock) {
                InventoryAlert a = new InventoryAlert();
                String alertType = (p.currentStock() != null && p.currentStock() == 0) ? "STOCK_OUT" : "LOW_STOCK";
                a.setAlertType(alertType);
                a.setProductId(p.productId());
                a.setLocationId(locationId);
                a.setMessage(alertType.equals("STOCK_OUT")
                        ? "Stock out: " + p.productName() + " (on hand: 0)"
                        : "Low stock: " + p.productName() + " (current: " + p.currentStock() + ", threshold: " + p.threshold() + ")");
                alertRepository.save(a);
            }
        } catch (Exception ignored) { }
        LocalDate today = LocalDate.now();
        LocalDate until = today.plusDays(nearExpiryDays);
        List<Batch> nearExpiry = batchRepository.findByLocationIdAndExpiryDateBetween(locationId, today, until);
        for (Batch b : nearExpiry) {
            InventoryAlert a = new InventoryAlert();
            a.setAlertType("NEAR_EXPIRY");
            a.setProductId(b.getProduct().getId());
            a.setBatchId(b.getId());
            a.setLocationId(locationId);
            a.setMessage("Batch " + b.getBatchNumber() + " (" + b.getProduct().getName() + ") expires on " + b.getExpiryDate());
            alertRepository.save(a);
        }
    }

    @Override
    @Transactional
    public void markAsRead(java.util.UUID alertId) {
        alertRepository.findById(alertId).ifPresent(a -> {
            a.setReadFlag(true);
            alertRepository.save(a);
        });
    }

    @Override
    @Transactional
    public void createUrgentPosAlert(UUID locationId, UUID productId, Integer missingQty) {
        String productName = "Unknown Product";
        try {
            productName = jdbcTemplate.queryForObject(
                "SELECT name FROM products WHERE product_id = ?",
                String.class,
                productId.toString()
            );
        } catch (Exception ignored) {}

        InventoryAlert a = new InventoryAlert();
        a.setAlertType("URGENT_POS_DEMAND");
        a.setProductId(productId);
        a.setLocationId(locationId);
        a.setMessage("POS Demand Alert: Insufficient stock for " + productName + ". POS attempted to checkout but was short by " + missingQty + " units.");
        a.setReadFlag(false);
        alertRepository.save(a);
    }

    private InventoryAlertDto toDto(InventoryAlert a) {
        return new InventoryAlertDto(
                a.getId(),
                a.getAlertType(),
                a.getProductId(),
                a.getBatchId(),
                a.getMessage(),
                a.getReadFlag(),
                a.getCreatedAt()
        );
    }
}
