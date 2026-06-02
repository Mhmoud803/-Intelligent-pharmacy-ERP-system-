package com.erp.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockTransferDTO {
    private Long id;
    private UUID productId;
    private String productName;
    private Long sourceWarehouseId;
    private UUID destinationInventoryId;
    private String destinationLocationName;
    private Integer transferredQty;
    private String status;
    private LocalDate transferDate;
}
