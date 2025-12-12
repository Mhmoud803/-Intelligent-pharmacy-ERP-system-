package com.erp.purchases.dto.po;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class POItemDTO {
    private Integer productId;
    private Integer qty;
    private BigDecimal unitPrice;
}
