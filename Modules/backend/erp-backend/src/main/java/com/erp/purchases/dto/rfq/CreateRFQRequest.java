package com.erp.purchases.dto.rfq;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRFQRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    private Long supplierId;
}
