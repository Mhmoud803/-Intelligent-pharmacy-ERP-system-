package com.erp.warehouse.enums;

/**
 * Status for warehouse transfers.
 * Stored as VARCHAR in database with CHECK constraint.
 */
public enum TransferStatus {
    PENDING,
    IN_TRANSIT,
    COMPLETED,
    CANCELLED
}
