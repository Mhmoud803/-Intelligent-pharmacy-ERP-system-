package com.erp.inventory.service;

import com.erp.inventory.dto.InventoryAlertDto;

import java.util.List;
import java.util.UUID;

public interface InventoryAlertService {

    List<InventoryAlertDto> getAlerts(UUID locationId, Boolean unreadOnly);

    void refreshAlerts(UUID locationId, int nearExpiryDays);

    void markAsRead(java.util.UUID alertId);

    void createUrgentPosAlert(UUID locationId, UUID productId, Integer missingQty);
}
