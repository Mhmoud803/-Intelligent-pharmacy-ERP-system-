package com.erp.warehouse.dto;

import java.time.LocalDate;
import java.util.List;

public record TransferResponse(
        Long id,
        Long sourceWarehouseId,
        String sourceWarehouseName,
        Long destinationWarehouseId,
        String destinationWarehouseName,
        LocalDate transferDate,
        Integer totalQuantity,
        String status,
        List<TransferItemResponse> items
) {}
