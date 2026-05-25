package com.erp.inventory.service;

import com.erp.inventory.dto.InventoryAlertDto;

import java.util.List;

public interface InventoryAlertService {

    List<InventoryAlertDto> getAlerts(Boolean unreadOnly);

    void refreshAlerts(int nearExpiryDays);

    void markAsRead(Long alertId);

    void createUrgentPosAlert(Integer productId, Integer missingQty);
}
