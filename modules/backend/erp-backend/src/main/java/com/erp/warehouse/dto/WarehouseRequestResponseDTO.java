package com.erp.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequestResponseDTO {
    private Long id;
    private UUID productId;
    private String productName;
    private UUID reqLocId;
    private String nodeName;
    private String locationName;
    private Integer requestedQty;
    private Integer currentWarehouseStock;
    private String status;
    private Integer supplierId;
    private LocalDate requestedDate;
}
