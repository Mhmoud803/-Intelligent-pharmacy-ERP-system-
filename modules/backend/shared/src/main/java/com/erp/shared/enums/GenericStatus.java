package com.erp.shared.enums;

/**
 * Generic status enum for orders, requests, and workflows
 * Maps to database generic_status_t enum
 */
public enum GenericStatus {
    DRAFT,
    OPEN,
    APPROVED,
    REJECTED,
    CLOSED,
    CANCELLED
}
