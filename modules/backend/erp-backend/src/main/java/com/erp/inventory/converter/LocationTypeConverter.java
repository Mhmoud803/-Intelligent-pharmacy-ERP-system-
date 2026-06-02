package com.erp.inventory.converter;

import com.erp.shared.enums.LocationType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converts between database lowercase enum values and Java uppercase enum constants
 * Database uses: warehouse, branch, supplier, hub, other
 * Java enum uses: WAREHOUSE, BRANCH, PHARMACY, STORE, ZONE, SECTION
 */
@Converter(autoApply = true)
public class LocationTypeConverter implements AttributeConverter<LocationType, String> {

    @Override
    public String convertToDatabaseColumn(LocationType attribute) {
        if (attribute == null) {
            return null;
        }
        // Map Java enum to database enum values
        switch (attribute) {
            case WAREHOUSE:
                return "WAREHOUSE";
            case BRANCH:
                return "BRANCH";
            case PHARMACY:
                return "BRANCH"; // Database doesn't have pharmacy, use branch
            case STORE:
                return "BRANCH"; // Database doesn't have store, use branch
            case ZONE:
                return "HUB"; // Map ZONE to hub
            case SECTION:
                return "OTHER"; // Map SECTION to other
            default:
                return attribute.name().toUpperCase();
        }
    }

    @Override
    public LocationType convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        // Map database enum values to Java enum
        switch (dbData.toLowerCase()) {
            case "warehouse":
                return LocationType.WAREHOUSE;
            case "branch":
                return LocationType.BRANCH;
            case "supplier":
                return LocationType.BRANCH; // Map supplier to branch
            case "hub":
                return LocationType.ZONE; // Map hub to zone
            case "other":
                return LocationType.SECTION; // Map other to section
            default:
                // Try direct uppercase conversion as fallback
                try {
                    return LocationType.valueOf(dbData.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return LocationType.BRANCH; // Default fallback
                }
        }
    }
}

