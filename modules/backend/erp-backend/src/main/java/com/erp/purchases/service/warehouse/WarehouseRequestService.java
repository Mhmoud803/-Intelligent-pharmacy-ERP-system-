package com.erp.purchases.service.warehouse;

import com.erp.purchases.dto.warehouse.ApproveRequestDTO;
import com.erp.purchases.dto.warehouse.CreateWarehouseRequestDTO;
import com.erp.purchases.dto.warehouse.WarehouseRequestDTO;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.entity.WarehouseRequest;
import com.erp.purchases.enums.WarehouseRequestStatus;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.WarehouseRequestRepository;
import com.erp.shared.enums.RFQStatus;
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
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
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
    public WarehouseRequestDTO createRequest(CreateWarehouseRequestDTO createDTO) {
        // Use native query to handle PostgreSQL enum casting
        repository.insertRequest(
                createDTO.getLocationId(),
                createDTO.getProductId(),
                createDTO.getSupplierId(),
                createDTO.getRequestedQty(),
                LocalDate.now(),
                WarehouseRequestStatus.OPEN.name());

        Long id = repository.getLastInsertedId();

        WarehouseRequest savedRequest = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        return mapToDTO(savedRequest);
    }

    @Transactional
    public WarehouseRequestDTO approveRequest(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be approved");
        }

        // Create RFQ when approving warehouse request using native SQL
        rfqRepository.insertRFQ(1L, LocalDate.now(), "DRAFT");
        Long rfqId = rfqRepository.getLastInsertedId();

        // Update warehouse request status to APPROVED using native query
        repository.updateStatusById(id, "APPROVED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        WarehouseRequestDTO dto = mapToDTO(request);
        // Add RFQ ID to the response so frontend knows it was created
        dto.setRfqId(rfqId);
        return dto;
    }

    @Transactional
    public WarehouseRequestDTO rejectRequest(Long id, ApproveRequestDTO rejectRequest) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be rejected");
        }

        // Use native query to handle PostgreSQL enum casting
        repository.updateStatusById(id, "REJECTED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        return mapToDTO(request);
    }

    @Transactional
    public WarehouseRequestDTO convertToRFQ(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be converted to RFQ");
        }

        if (request.getProductId() == null || request.getRequestedQty() == null) {
            throw new IllegalStateException("Warehouse request must have product and quantity to convert to RFQ");
        }

        // Create RFQ
        RFQ rfq = new RFQ();
        rfq.setUserId(1L); // Default user ID - should be from authenticated user
        rfq.setCreatedDate(LocalDate.now());
        rfq.setStatus(RFQStatus.DRAFT);
        RFQ savedRFQ = rfqRepository.save(rfq);

        // Create RFQ item from warehouse request
        RFQItem rfqItem = new RFQItem();
        rfqItem.setRfq(savedRFQ);
        rfqItem.setProductId(request.getProductId());
        rfqItem.setQty(request.getRequestedQty());
        rfqItemRepository.save(rfqItem);

        // Update warehouse request status to APPROVED (request has been processed)
        repository.updateStatusById(id, "APPROVED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        WarehouseRequestDTO dto = mapToDTO(request);
        dto.setRfqId(savedRFQ.getRfqId());
        return dto;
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
        // Map enum status to frontend expected format
        String status = request.getStatus().name().toLowerCase();
        if (status.equals("open")) {
            status = "pending";
        } else if (status.equals("approved")) {
            status = "approved";
        } else if (status.equals("rejected")) {
            status = "rejected";
        } else if (status.equals("closed") || status.equals("cancelled")) {
            status = "processing";
        }
        dto.setStatus(status);
        return dto;
    }
}
