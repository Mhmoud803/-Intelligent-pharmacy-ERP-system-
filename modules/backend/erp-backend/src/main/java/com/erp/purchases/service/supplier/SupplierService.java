package com.erp.purchases.service.supplier;

import com.erp.purchases.dto.supplier.SupplierCreateRequest;
import com.erp.purchases.dto.supplier.SupplierDTO;
import com.erp.purchases.dto.supplier.SupplierUpdateRequest;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.SupplierStatus;
import com.erp.purchases.entity.RFQ;
import com.erp.shared.enums.RFQStatus;
import com.erp.purchases.exception.BusinessException;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.purchases.repository.RFQRepository;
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

    @Transactional(readOnly = true)
    public List<com.erp.common.dto.LookupDto> findAllLookups() {
        return supplierRepository.findAllLookups();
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

        // Note: Business rule removed - RFQ no longer has supplier field in database
        // Previous rule: Supplier cannot be deactivated if linked to open RFQs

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

    @Transactional
    public void deleteSupplier(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
        
        // Delete the supplier
        supplierRepository.delete(supplier);
    }

    private SupplierDTO mapToDTO(Supplier supplier) {
        SupplierDTO dto = new SupplierDTO();
        dto.setId(supplier.getSupplierId());
        dto.setSupplierName(supplier.getSupplierName());
        dto.setSupplierPhone(supplier.getSupplierPhone());
        dto.setSupplierEmail(supplier.getSupplierEmail());
        dto.setCountry(supplier.getCountry());
        dto.setRating(supplier.getRating());
        dto.setCurrency(supplier.getCurrency());
        SupplierStatus activeStatus = supplier.getActiveStatus() != null
            ? supplier.getActiveStatus()
            : SupplierStatus.ACTIVE;
        dto.setActiveStatus(activeStatus.name());
        return dto;
    }
}
