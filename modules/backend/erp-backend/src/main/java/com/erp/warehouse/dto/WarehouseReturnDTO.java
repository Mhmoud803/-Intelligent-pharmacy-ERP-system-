package com.erp.warehouse.dto;

import com.erp.warehouse.enums.WarehouseReturnStatus;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class WarehouseReturnDTO {
    private Long id;
    private Long transferId;
    private LocalDate returnDate;
    private WarehouseReturnStatus status;
    private List<WarehouseReturnItemDTO> items;

    @Data
    public static class WarehouseReturnItemDTO {
        private Long id;
        private UUID productId;
        private UUID locationId;
        private Integer quantity;
    }
}
