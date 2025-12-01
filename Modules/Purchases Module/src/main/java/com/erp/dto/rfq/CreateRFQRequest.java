package com.erp.dto.rfq;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRFQRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    private Long supplierId;

    @NotEmpty(message = "At least one product is required")
    @Valid
    private List<RFQItemCreateRequest> items;
}
