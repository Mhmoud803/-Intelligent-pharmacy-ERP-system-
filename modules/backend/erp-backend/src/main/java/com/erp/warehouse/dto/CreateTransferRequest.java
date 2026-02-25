package com.erp.warehouse.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record CreateTransferRequest(

        @NotNull(message = "Source warehouse ID is required")
        @Positive(message = "Source warehouse ID must be positive")
        Long sourceWarehouseId,

        @NotNull(message = "Destination warehouse ID is required")
        @Positive(message = "Destination warehouse ID must be positive")
        Long destinationWarehouseId,

        @NotEmpty(message = "At least one transfer item is required")
        @Valid
        List<TransferItemDTO> items
) {}
