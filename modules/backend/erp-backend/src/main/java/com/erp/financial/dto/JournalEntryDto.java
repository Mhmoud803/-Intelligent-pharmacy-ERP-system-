package com.erp.financial.dto;

import java.time.LocalDate;
import java.util.List;

public record JournalEntryDto(
        Long id,
        String entryNumber,
        LocalDate entryDate,
        String referenceType,
        Long referenceId,
        String description,
        String status,
        List<JournalEntryLineDto> lines
) {
}
