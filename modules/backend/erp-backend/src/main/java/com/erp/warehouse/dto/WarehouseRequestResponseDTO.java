package com.erp.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequestResponseDTO {
    private Long id;
    private Integer productId;
    private String productName;
    private Integer reqLocId;
    private String nodeName;
    private Integer requestedQty;
    private Integer currentWarehouseStock;
    private String status;
    private Integer supplierId;
    private LocalDate requestedDate;
}
