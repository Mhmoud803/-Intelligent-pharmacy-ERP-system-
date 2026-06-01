package com.erp.purchases.converter;

import com.erp.purchases.enums.PurchaseOrderStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converts between database generic_status_t enum values and Java PurchaseOrderStatus enum constants
 * Database uses: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED (lowercase in DB)
 * Java enum uses: PENDING, APPROVED, CONVERTED, CANCELLED, COMPLETED
 */
@Converter(autoApply = true)
public class PurchaseOrderStatusConverter implements AttributeConverter<PurchaseOrderStatus, String> {

    @Override
    public String convertToDatabaseColumn(PurchaseOrderStatus attribute) {
        if (attribute == null) {
            return null;
        }
        // Map Java enum to database enum values
        switch (attribute) {
            case PENDING:
                return "DRAFT"; // Map PENDING to DRAFT
            case PENDING_FINANCE_APPROVAL:
                return "PENDING_FINANCE_APPROVAL";
            case READY_FOR_RECEIVING:
                return "READY_FOR_RECEIVING";
            case RECEIVED:
                return "RECEIVED";
            case RETURNED_TO_SUPPLIER:
                return "RETURNED_TO_SUPPLIER";
            case RETURN_ACCEPTED:
                return "RETURN_ACCEPTED";
            case AWAITING_REPLACEMENT:
                return "AWAITING_REPLACEMENT";
            case VENDOR_REJECTED_RETURN:
                return "VENDOR_REJECTED_RETURN";
            case RECEIVED_AS_DAMAGED:
                return "RECEIVED_AS_DAMAGED";
            case APPROVED:
                return "APPROVED";
            case CONVERTED:
                return "APPROVED"; // Map CONVERTED to APPROVED
            case CANCELLED:
                return "CANCELLED";
            case COMPLETED:
                return "CLOSED"; // Map COMPLETED to CLOSED
            default:
                return attribute.name();
        }
    }

    @Override
    public PurchaseOrderStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        // Map database enum values to Java enum
        switch (dbData.toUpperCase()) {
            case "DRAFT":
            case "OPEN":
                return PurchaseOrderStatus.PENDING;
            case "PENDING_FINANCE_APPROVAL":
                return PurchaseOrderStatus.PENDING_FINANCE_APPROVAL;
            case "READY_FOR_RECEIVING":
                return PurchaseOrderStatus.READY_FOR_RECEIVING;
            case "RECEIVED":
                return PurchaseOrderStatus.RECEIVED;
            case "RETURNED_TO_SUPPLIER":
                return PurchaseOrderStatus.RETURNED_TO_SUPPLIER;
            case "RETURN_ACCEPTED":
                return PurchaseOrderStatus.RETURN_ACCEPTED;
            case "AWAITING_REPLACEMENT":
                return PurchaseOrderStatus.AWAITING_REPLACEMENT;
            case "VENDOR_REJECTED_RETURN":
                return PurchaseOrderStatus.VENDOR_REJECTED_RETURN;
            case "RECEIVED_AS_DAMAGED":
                return PurchaseOrderStatus.RECEIVED_AS_DAMAGED;
            case "APPROVED":
                return PurchaseOrderStatus.APPROVED;
            case "REJECTED":
                return PurchaseOrderStatus.CANCELLED;
            case "CLOSED":
                return PurchaseOrderStatus.COMPLETED;
            case "CANCELLED":
                return PurchaseOrderStatus.CANCELLED;
            default:
                // Try direct conversion as fallback
                try {
                    return PurchaseOrderStatus.valueOf(dbData.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return PurchaseOrderStatus.PENDING; // Default fallback
                }
        }
    }
}

