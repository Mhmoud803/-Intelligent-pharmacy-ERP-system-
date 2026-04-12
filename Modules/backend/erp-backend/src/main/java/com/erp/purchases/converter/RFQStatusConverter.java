package com.erp.purchases.converter;

import com.erp.shared.enums.RFQStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converts between database generic_status_t enum values and Java RFQStatus enum constants
 * Database uses: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED (generic_status_t)
 * Java enum uses: DRAFT, PENDING_APPROVAL, QUOTED, CONVERTED
 */
@Converter(autoApply = true)
public class RFQStatusConverter implements AttributeConverter<RFQStatus, String> {

    @Override
    public String convertToDatabaseColumn(RFQStatus attribute) {
        if (attribute == null) {
            return null;
        }
        // Map Java enum to database enum values
        switch (attribute) {
            case DRAFT:
                return "DRAFT";
            case PENDING_APPROVAL:
                return "OPEN"; // Map PENDING_APPROVAL to OPEN
            case QUOTED:
                return "APPROVED"; // Map QUOTED to APPROVED
            case CONVERTED:
                return "CLOSED"; // Map CONVERTED to CLOSED
            default:
                return attribute.name();
        }
    }

    @Override
    public RFQStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        // Map database enum values to Java enum
        switch (dbData.toUpperCase()) {
            case "DRAFT":
                return RFQStatus.DRAFT;
            case "OPEN":
                return RFQStatus.PENDING_APPROVAL; // Map OPEN to PENDING_APPROVAL
            case "APPROVED":
                return RFQStatus.QUOTED; // Map APPROVED to QUOTED (or could be PENDING_APPROVAL)
            case "REJECTED":
                return RFQStatus.DRAFT; // Map REJECTED to DRAFT
            case "CLOSED":
                return RFQStatus.CONVERTED; // Map CLOSED to CONVERTED
            case "CANCELLED":
                return RFQStatus.DRAFT; // Map CANCELLED to DRAFT
            default:
                // Try direct conversion as fallback
                try {
                    return RFQStatus.valueOf(dbData.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return RFQStatus.DRAFT; // Default fallback
                }
        }
    }
}

