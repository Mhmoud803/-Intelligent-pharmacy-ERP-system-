package com.erp.inventory.service;

import com.erp.inventory.dto.InventoryAlertDto;

import java.util.List;
import java.util.UUID;

public interface InventoryAlertService {

    List<InventoryAlertDto> getAlerts(Boolean unreadOnly);

    void refreshAlerts(int nearExpiryDays);

    void markAsRead(java.util.UUID alertId);

    void createUrgentPosAlert(UUID productId, Integer missingQty);
}
