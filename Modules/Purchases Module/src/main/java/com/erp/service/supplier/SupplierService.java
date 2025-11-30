package com.erp.service.supplier;

import com.erp.dto.supplier.SupplierCreateRequest;
import com.erp.dto.supplier.SupplierDTO;
import com.erp.dto.supplier.SupplierUpdateRequest;
import com.erp.entity.Supplier;
import com.erp.entity.SupplierStatus;
import com.erp.entity.RFQ;
import com.erp.entity.RFQStatus;
import com.erp.exception.BusinessException;
import com.erp.exception.ResourceNotFoundException;
import com.erp.repository.SupplierRepository;
import com.erp.repository.RFQRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final RFQRepository rfqRepository;

    public SupplierService(SupplierRepository supplierRepository, RFQRepository rfqRepository) {
        this.supplierRepository = supplierRepository;
        this.rfqRepository = rfqRepository;
    }

    @Transactional
    public SupplierDTO createSupplier(SupplierCreateRequest request) {
        // Business Rule: Supplier email must be unique
        if (supplierRepository.existsBySupplierEmail(request.getSupplierEmail())) {
            throw new BusinessException("Supplier with email " + request.getSupplierEmail() + " already exists");
        }

        Supplier supplier = new Supplier();
        supplier.setSupplierName(request.getSupplierName());
        supplier.setSupplierPhone(request.getSupplierPhone());
        supplier.setSupplierEmail(request.getSupplierEmail());
        supplier.setCountry(request.getCountry());
        supplier.setRating(request.getRating());
        supplier.setCurrency(request.getCurrency());
        supplier.setActiveStatus(SupplierStatus.ACTIVE);

        Supplier saved = supplierRepository.save(supplier);
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<SupplierDTO> getAllSuppliers() {
        return supplierRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SupplierDTO getSupplierById(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
        return mapToDTO(supplier);
    }

    @Transactional
    public SupplierDTO updateSupplier(Long id, SupplierUpdateRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        // Business Rule: If email is being updated, check uniqueness
        if (request.getSupplierEmail() != null && 
            !request.getSupplierEmail().equals(supplier.getSupplierEmail())) {
            if (supplierRepository.existsBySupplierEmail(request.getSupplierEmail())) {
                throw new BusinessException("Supplier with email " + request.getSupplierEmail() + " already exists");
            }
            supplier.setSupplierEmail(request.getSupplierEmail());
        }

        if (request.getSupplierName() != null) {
            supplier.setSupplierName(request.getSupplierName());
        }
        if (request.getSupplierPhone() != null) {
            supplier.setSupplierPhone(request.getSupplierPhone());
        }
        if (request.getCountry() != null) {
            supplier.setCountry(request.getCountry());
        }
        if (request.getRating() != null) {
            supplier.setRating(request.getRating());
        }
        if (request.getCurrency() != null) {
            supplier.setCurrency(request.getCurrency());
        }

        Supplier updated = supplierRepository.save(supplier);
        return mapToDTO(updated);
    }

    @Transactional
    public void changeSupplierStatus(Long id, boolean active) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        // Business Rule: Supplier cannot be deactivated if linked to open RFQs
        if (!active) {
            List<RFQ> openRFQs = rfqRepository.findBySupplierIdAndStatusIn(
                    id, 
                    List.of(RFQStatus.DRAFT, RFQStatus.PENDING_APPROVAL)
            );
            if (!openRFQs.isEmpty()) {
                throw new BusinessException("Cannot deactivate supplier. Supplier has " + 
                        openRFQs.size() + " open RFQ(s)");
            }
        }

        supplier.setActiveStatus(active ? SupplierStatus.ACTIVE : SupplierStatus.INACTIVE);
        supplierRepository.save(supplier);
    }

    @Transactional(readOnly = true)
    public List<SupplierDTO> searchSuppliers(String name, String phone) {
        List<Supplier> suppliers = supplierRepository.searchSuppliers(name, phone);
        return suppliers.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private SupplierDTO mapToDTO(Supplier supplier) {
        SupplierDTO dto = new SupplierDTO();
        dto.setSupplierId(supplier.getSupplierId());
        dto.setSupplierName(supplier.getSupplierName());
        dto.setSupplierPhone(supplier.getSupplierPhone());
        dto.setSupplierEmail(supplier.getSupplierEmail());
        dto.setCountry(supplier.getCountry());
        dto.setRating(supplier.getRating());
        dto.setCurrency(supplier.getCurrency());
        dto.setActiveStatus(supplier.getActiveStatus().name());
        return dto;
    }
}

