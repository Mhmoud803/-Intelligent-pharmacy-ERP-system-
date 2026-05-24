package com.erp.financial.dto;

public record GlAccountDto(
        Long id,
        String accountCode,
        String accountName,
        String accountCategory,
        boolean allowPosting,
        boolean active
) {
}
