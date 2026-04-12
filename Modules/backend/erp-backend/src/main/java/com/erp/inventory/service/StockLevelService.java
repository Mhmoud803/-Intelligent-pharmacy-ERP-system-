package com.erp.inventory.service;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;

import java.util.List;

public interface StockLevelService {

    List<StockLevelDto> search(Integer productId, Integer locationId);

    StockLevelDto create(UpsertStockLevelRequest request);

    StockLevelDto getStockLevel(Integer id);

    StockLevelDto update(Integer id, UpsertStockLevelRequest request);

    void delete(Integer id);
}
