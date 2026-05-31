package com.erp.inventory.service;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;

import java.util.List;

import java.util.UUID;

public interface StockLevelService {

    List<StockLevelDto> search(UUID productId, UUID locationId);

    StockLevelDto create(UpsertStockLevelRequest request);

    StockLevelDto getStockLevel(UUID id);

    StockLevelDto update(UUID id, UpsertStockLevelRequest request);

    void delete(UUID id);
}
