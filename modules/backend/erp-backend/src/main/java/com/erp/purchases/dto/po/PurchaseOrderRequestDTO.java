package com.erp.purchases.dto.po;

import lombok.Data;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class PurchaseOrderRequestDTO {

    @NotNull(message = "يجب اختيار مورد")
    @Min(value = 1, message = "رقم المورد غير صالح")
    private Integer supplierId;

    private Long rfqId;
    private List<PurchaseOrderItemRequestDTO> items;
}
