package com.erp.warehouse.enums;

/**
 * Status for goods receipts.
 * <ul>
 *   <li>PENDING   – awaiting inspection / processing</li>
 *   <li>BLOCKED   – "Receive and Block Stock"</li>
 *   <li>RELEASED  – "Release Stock"</li>
 *   <li>REJECTED  – "Reject stock / return initiation"</li>
 * </ul>
 */
public enum GoodsReceiptStatus {
    PENDING,
    BLOCKED,
    RELEASED,
    REJECTED
}
