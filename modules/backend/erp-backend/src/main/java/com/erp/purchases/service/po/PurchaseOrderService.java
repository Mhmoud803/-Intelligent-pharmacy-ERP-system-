package com.erp.purchases.service.po;

import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.shared.entity.Supplier;
import com.erp.purchases.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    // Note: UserRepository would be needed if we want to fetch user names
    // For now, we'll use a placeholder

    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getAllPurchaseOrders() {
        List<PurchaseOrder> pos = purchaseOrderRepository.findAll();
        return pos.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PurchaseOrderDTO getPurchaseOrderById(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        return mapToDTO(po);
    }

    @Transactional
    public PurchaseOrderDTO approvePurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        
        if (po.getStatus() != PurchaseOrderStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchase orders can be approved");
        }
        
        po.setStatus(PurchaseOrderStatus.APPROVED);
        PurchaseOrder saved = purchaseOrderRepository.save(po);
        return mapToDTO(saved);
    }

    @Transactional
    public PurchaseOrderDTO cancelPurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        
        if (po.getStatus() != PurchaseOrderStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchase orders can be cancelled");
        }
        
        po.setStatus(PurchaseOrderStatus.CANCELLED);
        PurchaseOrder saved = purchaseOrderRepository.save(po);
        return mapToDTO(saved);
    }

    private PurchaseOrderDTO mapToDTO(PurchaseOrder po) {
        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        
        // Basic fields
        dto.setPoId(po.getPoId());
        // po_number is already stored as string (e.g., "PO-1001")
        dto.setPoNumber(po.getPoNumber() != null ? po.getPoNumber() : "PO-" + String.format("%04d", po.getPoId()));
        dto.setOrderDate(po.getOrderDate());
        dto.setExpectedDate(po.getExpectedDate());
        dto.setTotalAmount(po.getTotalAmount() != null ? po.getTotalAmount() : 0);
        dto.setStatus(po.getStatus() != null ? po.getStatus().name() : "PENDING");
        
        // RFQ relationship
        dto.setRfqId(po.getRfqId());
        
        // Alias for frontend compatibility
        dto.setCreatedDate(po.getOrderDate());
        
        // Related entities
        dto.setSupplierId(po.getSupplierId());
        dto.setRequestedBy(po.getRequestedBy());
        
        // Fetch supplier name
        if (po.getSupplierId() != null) {
            supplierRepository.findById(po.getSupplierId().longValue())
                    .ifPresent(supplier -> dto.setSupplierName(supplier.getSupplierName()));
        } else {
            dto.setSupplierName("Unknown Supplier");
        }
        
        // Set requested by name (placeholder - would need UserRepository)
        if (po.getRequestedBy() != null) {
            dto.setRequestedByName("User " + po.getRequestedBy());
        } else {
            dto.setRequestedByName("User N/A");
        }
        
        // Calculate delivery time and status
        calculateDeliveryMetrics(dto, po);
        
        // Set action flags
        setActionFlags(dto, po);
        
        return dto;
    }

    private void calculateDeliveryMetrics(PurchaseOrderDTO dto, PurchaseOrder po) {
        LocalDate today = LocalDate.now();
        PurchaseOrderStatus status = po.getStatus();
        
        // Only calculate delivery time for APPROVED, CONVERTED, or COMPLETED orders
        if (status == PurchaseOrderStatus.APPROVED || 
            status == PurchaseOrderStatus.CONVERTED || 
            status == PurchaseOrderStatus.COMPLETED) {
            
            if (po.getOrderDate() != null && po.getExpectedDate() != null) {
                // Calculate total delivery time (expected_date - order_date)
                long deliveryTime = ChronoUnit.DAYS.between(po.getOrderDate(), po.getExpectedDate());
                dto.setDeliveryTimeDays((int) deliveryTime);
                
                // Calculate delivery status
                if (status == PurchaseOrderStatus.COMPLETED) {
                    dto.setDeliveryStatus("Completed");
                } else if (status == PurchaseOrderStatus.CONVERTED) {
                    dto.setDeliveryStatus("In Progress");
                } else {
                    // For APPROVED status, check if on time, delayed, or due today
                    long daysUntilDue = ChronoUnit.DAYS.between(today, po.getExpectedDate());
                    
                    if (daysUntilDue > 0) {
                        dto.setDeliveryStatus("On Time");
                        dto.setDaysRemaining((int) daysUntilDue);
                    } else if (daysUntilDue == 0) {
                        dto.setDeliveryStatus("Due Today");
                        dto.setDaysRemaining(0);
                    } else {
                        dto.setDeliveryStatus("Delayed");
                        dto.setDaysDelayed((int) Math.abs(daysUntilDue));
                    }
                }
            } else {
                dto.setDeliveryStatus("N/A");
            }
        } else if (status == PurchaseOrderStatus.PENDING) {
            dto.setDeliveryStatus("N/A");
            dto.setDeliveryTimeDays(null);
        } else if (status == PurchaseOrderStatus.CANCELLED) {
            dto.setDeliveryStatus("Cancelled");
            dto.setDeliveryTimeDays(null);
        }
    }

    private void setActionFlags(PurchaseOrderDTO dto, PurchaseOrder po) {
        PurchaseOrderStatus status = po.getStatus();
        
        dto.setCanApprove(status == PurchaseOrderStatus.PENDING);
        dto.setCanCancel(status == PurchaseOrderStatus.PENDING);
        dto.setIsLocked(status == PurchaseOrderStatus.COMPLETED || 
                       status == PurchaseOrderStatus.CONVERTED || 
                       status == PurchaseOrderStatus.CANCELLED);
    }
}

