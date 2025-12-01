package com.erp.service.warehouse;

import com.erp.dto.warehouse.ApproveRequestDTO;
import com.erp.dto.warehouse.WarehouseRequestDTO;
import com.erp.entity.*;
import com.erp.enums.WarehouseRequestStatus;
import com.erp.exception.ResourceNotFoundException;
import com.erp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseRequestService {

    private final WarehouseRequestRepository repository;
    private final ProductRepository productRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final SupplierRepository supplierRepository;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Transactional(readOnly = true)
    public List<WarehouseRequestDTO> getAllRequests() {
        List<WarehouseRequest> requests = repository.findAll();
        return requests.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WarehouseRequestDTO getRequestById(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        return mapToDTO(request);
    }

    @Transactional
    public WarehouseRequestDTO approveRequest(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        
        if (request.getStatus() != WarehouseRequestStatus.PENDING) {
            throw new IllegalStateException("Only pending requests can be approved");
        }
        
        request.setStatus(WarehouseRequestStatus.APPROVED);
        WarehouseRequest saved = repository.save(request);
        return mapToDTO(saved);
    }

    @Transactional
    public WarehouseRequestDTO rejectRequest(Long id, ApproveRequestDTO rejectRequest) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        
        if (request.getStatus() != WarehouseRequestStatus.PENDING) {
            throw new IllegalStateException("Only pending requests can be rejected");
        }
        
        request.setStatus(WarehouseRequestStatus.REJECTED);
        WarehouseRequest saved = repository.save(request);
        return mapToDTO(saved);
    }

    private WarehouseRequestDTO mapToDTO(WarehouseRequest request) {
        WarehouseRequestDTO dto = new WarehouseRequestDTO();
        dto.setId(request.getId());
        
        // Map location ID to branch name
        String branchName = getBranchName(request.getLocationId());
        dto.setBranch(branchName);
        dto.setLocation("الموقع " + (request.getLocationId() != null ? request.getLocationId() : "غير محدد"));
        dto.setRequestedBy("مستخدم " + (request.getLocationId() != null ? request.getLocationId() : "غير محدد"));
        
        // Format date
        dto.setRequestDate(request.getRequestedDate() != null 
                ? request.getRequestedDate().format(DATE_FORMATTER) 
                : LocalDate.now().format(DATE_FORMATTER));
        
        // Set quantity as total items
        dto.setTotalItems(request.getRequestedQty() != null ? request.getRequestedQty() : 0);
        
        // Fetch product details
        String productName = "غير محدد";
        Integer productId = request.getProductId();
        if (productId != null) {
            Optional<Product> productOpt = productRepository.findByProductId(productId.longValue());
            if (productOpt.isPresent()) {
                Product product = productOpt.get();
                productName = product.getName() != null ? product.getName() : "دواء غير محدد";
                dto.setProductId(productId);
                dto.setProductName(productName);
            } else {
                dto.setProductId(productId);
                dto.setProductName("دواء غير محدد");
            }
        }
        dto.setQuantity(request.getRequestedQty());
        
        // Fetch supplier details
        String supplierName = "غير محدد";
        Integer supplierId = request.getSupplierId();
        if (supplierId != null) {
            Optional<Supplier> supplierOpt = supplierRepository.findById(supplierId.longValue());
            if (supplierOpt.isPresent()) {
                supplierName = supplierOpt.get().getSupplierName();
                dto.setSupplierId(supplierId);
                dto.setSupplierName(supplierName);
            } else {
                dto.setSupplierId(supplierId);
                dto.setSupplierName("Supplier " + supplierId);
            }
        }
        
        // Calculate estimated value from Supplier_Product table
        double estimatedUnitPrice = 50.0; // Default fallback
        if (supplierId != null && productId != null) {
            Optional<SupplierProduct> spOpt = supplierProductRepository.findBySupplierIdAndProductId(supplierId, productId);
            if (spOpt.isPresent() && spOpt.get().getPrice() != null) {
                estimatedUnitPrice = spOpt.get().getPrice();
            } else {
                // Fallback to product selling price
                if (productId != null) {
                    Optional<Product> productOpt = productRepository.findByProductId(productId.longValue());
                    if (productOpt.isPresent() && productOpt.get().getSellingPrice() != null) {
                        estimatedUnitPrice = productOpt.get().getSellingPrice();
                    }
                }
            }
        }
        
        double estimatedTotal = (request.getRequestedQty() != null ? request.getRequestedQty() : 0) * estimatedUnitPrice;
        dto.setTotalValue(String.format("%.2f", estimatedTotal));
        
        // Set priority based on quantity
        String priority = determinePriority(request.getRequestedQty());
        dto.setPriority(priority);
        
        // Map status
        dto.setStatus(request.getStatus().name().toLowerCase());
        
        // Create items list with single item (current structure has one product per request)
        WarehouseRequestDTO.RequestItemDTO item = new WarehouseRequestDTO.RequestItemDTO();
        item.setProductId(productId);
        // Use real product name, fallback to Arabic "دواء" instead of "Product"
        item.setProductName(productName != null && !productName.equals("غير محدد") ? productName : 
                           (productId != null ? "دواء رقم " + productId : "دواء غير محدد"));
        item.setQuantity(request.getRequestedQty());
        item.setUnitPrice(String.format("%.2f", estimatedUnitPrice));
        item.setTotalPrice(String.format("%.2f", estimatedTotal));
        dto.setItems(Collections.singletonList(item));
        
        return dto;
    }
    
    private String getBranchName(Integer locationId) {
        if (locationId == null) {
            return "فرع غير محدد";
        }
        // Map location IDs to branch names
        switch (locationId) {
            case 1: return "الفرع الشمالي";
            case 2: return "الفرع الجنوبي";
            case 3: return "الفرع الشرقي";
            case 4: return "الفرع الغربي";
            case 5: return "الفرع المركزي";
            default: return "فرع " + locationId;
        }
    }
    
    private String determinePriority(Integer qty) {
        if (qty == null || qty == 0) {
            return "منخفض";
        } else if (qty > 1000) {
            return "عالي";
        } else if (qty > 500) {
            return "متوسط";
        } else {
            return "منخفض";
        }
    }
}

