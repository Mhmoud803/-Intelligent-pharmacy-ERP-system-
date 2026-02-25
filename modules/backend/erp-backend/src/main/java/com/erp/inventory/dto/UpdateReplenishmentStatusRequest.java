package com.erp.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request to transition replenishment request status.
 * Allowed: DRAFT/OPEN -> APPROVED -> SENT -> RECEIVED.
 */
public record UpdateReplenishmentStatusRequest(
        @NotBlank
        @Pattern(regexp = "DRAFT|OPEN|APPROVED|SENT|RECEIVED|REJECTED|CLOSED|CANCELLED", message = "Invalid status")
        String status
) {}
