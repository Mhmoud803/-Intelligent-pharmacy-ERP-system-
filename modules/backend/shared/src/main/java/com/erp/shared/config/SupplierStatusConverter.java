package com.erp.shared.config;

import com.erp.shared.enums.SupplierStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SupplierStatusConverter implements AttributeConverter<SupplierStatus, String> {

    @Override
    public String convertToDatabaseColumn(SupplierStatus attribute) {
        if (attribute == null) {
            return null;
        }
        return attribute.name().toLowerCase();
    }

    @Override
    public SupplierStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return SupplierStatus.ACTIVE;
        }
        return SupplierStatus.valueOf(dbData.trim().toUpperCase());
    }
}
