package com.erp.purchases.dto.po;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PurchaseOrderDTO {
    // Basic fields
    private Long poId;
    private String poNumber; // Formatted as "PO-XXXX" for display
    private LocalDate orderDate;
    private LocalDate expectedDate;
    private Integer totalAmount; // In base currency units
    private String status;
    
    // Related entities
    private Integer supplierId;
    private String supplierName;
    private Integer requestedBy;
    private String requestedByName;
    
    // Calculated fields
    private Integer deliveryTimeDays; // expected_date - order_date
    private String deliveryStatus; // "On Time", "Delayed", "Due Today", "In Progress", "N/A"
    private Integer daysRemaining; // For countdown (if approved and not yet due)
    private Integer daysDelayed; // For delayed orders
    
    // Status-specific flags
    private Boolean canApprove; // true if status is PENDING
    private Boolean canCancel; // true if status is PENDING
    private Boolean isLocked; // true if status is COMPLETED, CONVERTED, or CANCELLED
    
    // RFQ relationship
    private Long rfqId; // Link to RFQ
    
    // Alias for frontend compatibility
    private LocalDate createdDate; // Alias for orderDate
}

