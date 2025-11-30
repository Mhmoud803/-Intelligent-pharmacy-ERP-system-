package com.erp.service.warehouse;

import com.erp.dto.warehouse.ApproveRequestDTO;
import com.erp.dto.warehouse.WarehouseRequestDTO;
import com.erp.entity.WarehouseRequest;
import com.erp.enums.WarehouseRequestStatus;
import com.erp.exception.ResourceNotFoundException;
import com.erp.repository.WarehouseRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseRequestService {

    private final WarehouseRequestRepository repository;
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
        dto.setBranch("فرع " + (request.getLocationId() != null ? request.getLocationId() : "غير محدد"));
        dto.setLocation("الموقع " + (request.getLocationId() != null ? request.getLocationId() : "غير محدد"));
        dto.setRequestedBy("مستخدم " + (request.getLocationId() != null ? request.getLocationId() : "غير محدد"));
        dto.setRequestDate(request.getRequestedDate() != null 
                ? request.getRequestedDate().format(DATE_FORMATTER) 
                : LocalDate.now().format(DATE_FORMATTER));
        dto.setTotalItems(request.getRequestedQty() != null ? request.getRequestedQty() : 0);
        dto.setTotalValue("0.00");
        dto.setPriority("متوسط");
        dto.setStatus(request.getStatus().name().toLowerCase());
        return dto;
    }
}

