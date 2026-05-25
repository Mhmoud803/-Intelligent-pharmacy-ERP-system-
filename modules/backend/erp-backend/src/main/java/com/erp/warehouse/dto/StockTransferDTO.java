package com.erp.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockTransferDTO {
    private Long id;
    private Integer productId;
    private String productName;
    private Long sourceWarehouseId;
    private Integer destinationInventoryId;
    private Integer transferredQty;
    private String status;
    private LocalDate transferDate;
}
