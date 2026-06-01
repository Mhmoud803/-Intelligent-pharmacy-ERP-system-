package com.erp.common.dto;

import java.util.UUID;

public record UUIDLookupDto(
        UUID id,
        String name
) {
}
