package com.erp.warehouse.dto;

import com.erp.warehouse.enums.InspectionStatus;
import jakarta.validation.constraints.NotNull;

public record InspectReceiptRequest(

        @NotNull(message = "Inspection decision is required (PASSED or FAILED)")
        InspectionStatus decision,

        Long inspectedBy,

        String notes
) {}
