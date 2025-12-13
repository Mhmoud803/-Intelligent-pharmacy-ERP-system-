package com.erp.inventory.converter;

import com.erp.inventory.enums.StockType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converts between database lowercase enum values and Java uppercase enum constants
 * Database uses: available, reserved, quarantine, damaged
 * Java enum uses: AVAILABLE, SELLABLE, DAMAGED, EXPIRED, QUARANTINE
 */
@Converter(autoApply = true)
public class StockTypeConverter implements AttributeConverter<StockType, String> {

    @Override
    public String convertToDatabaseColumn(StockType attribute) {
        if (attribute == null) {
            return null;
        }
        // Map Java enum to database enum values
        switch (attribute) {
            case AVAILABLE:
                return "available";
            case SELLABLE:
                return "available"; // Map SELLABLE to available
            case DAMAGED:
                return "damaged";
            case EXPIRED:
                return "damaged"; // Map EXPIRED to damaged (or could be separate)
            case QUARANTINE:
                return "quarantine";
            default:
                return attribute.name().toLowerCase();
        }
    }

    @Override
    public StockType convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        // Map database enum values to Java enum
        switch (dbData.toLowerCase()) {
            case "available":
                return StockType.AVAILABLE;
            case "reserved":
                return StockType.AVAILABLE; // Map reserved to available
            case "damaged":
                return StockType.DAMAGED;
            case "quarantine":
                return StockType.QUARANTINE;
            case "expired":
                return StockType.EXPIRED;
            default:
                // Try direct uppercase conversion as fallback
                try {
                    return StockType.valueOf(dbData.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return StockType.AVAILABLE; // Default fallback
                }
        }
    }
}

