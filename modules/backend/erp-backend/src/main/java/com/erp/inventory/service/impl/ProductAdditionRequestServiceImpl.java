package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CreateProductAdditionRequest;
import com.erp.inventory.dto.ProductAdditionRequestDTO;
import com.erp.inventory.dto.CreateProductRequest;
import com.erp.inventory.dto.ProductDto;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.MissingProductLog;
import com.erp.inventory.entity.ProductAdditionRequest;
import com.erp.inventory.entity.ProductAdditionRequestStatus;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.MissingProductLogRepository;
import com.erp.inventory.repository.ProductAdditionRequestRepository;
import com.erp.inventory.service.ProductAdditionRequestService;
import com.erp.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductAdditionRequestServiceImpl implements ProductAdditionRequestService {

    private final ProductAdditionRequestRepository repository;
    private final LocationRepository locationRepository;
    private final MissingProductLogRepository missingLogRepository;
    private final ProductService productService;

    @Override
    @Transactional
    public ProductAdditionRequestDTO createRequest(CreateProductAdditionRequest request) {
        Location requestingLocation = locationRepository.findById(request.getRequestingLocationId())
                .orElseThrow(() -> new RuntimeException("Requesting location not found"));

        UUID assignedLocationId = null;
        if (requestingLocation.getParentLocation() != null) {
            assignedLocationId = requestingLocation.getParentLocation().getId();
        } else {
            // Fallback to Main Warehouse if no parent
            Location mainWarehouse = locationRepository.findAll().stream()
                    .filter(loc -> loc.getParentLocation() == null && loc.getLocationType() == com.erp.shared.enums.LocationType.WAREHOUSE)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Main warehouse not found"));
            assignedLocationId = mainWarehouse.getId();
        }

        ProductAdditionRequest entity = new ProductAdditionRequest();
        entity.setMissingLogId(request.getMissingLogId());
        entity.setRequestedName(request.getRequestedName());
        entity.setDescription(request.getDescription());
        entity.setRequestingLocationId(request.getRequestingLocationId());
        entity.setCurrentAssignedLocationId(assignedLocationId);
        entity.setStatus(ProductAdditionRequestStatus.PENDING);

        entity = repository.save(entity);
        return mapToDto(entity);
    }

    @Override
    @Transactional
    public ProductAdditionRequestDTO forwardRequest(Long id, UUID forwardingLocationId) {
        ProductAdditionRequest entity = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ProductAdditionRequest not found"));

        Location forwardingLocation = locationRepository.findById(forwardingLocationId)
                .orElseThrow(() -> new RuntimeException("Forwarding location not found"));

        // Only allow forwarding if it's currently assigned here
        if (!forwardingLocationId.equals(entity.getCurrentAssignedLocationId())) {
            throw new RuntimeException("You cannot forward a request that is not assigned to your location");
        }

        // Logic: if it's a Normal Warehouse, forward to its parent or Main Warehouse
        Location parent = forwardingLocation.getParentLocation();
        if (parent != null) {
            entity.setCurrentAssignedLocationId(parent.getId());
        } else if (Boolean.TRUE.equals(forwardingLocation.getIsDirectToMain())) {
            // Find Main Warehouse (e.g. parent = null and type = MAIN_WAREHOUSE)
            // For simplicity, we just set it to the forwarding location if it's already main,
            // but if we are forwarding, we assume we want to send it UP.
            // Ideally, the client provides the target UUID, but the plan says "forward to main".
            // Let's find the main warehouse.
            Location mainWarehouse = locationRepository.findAll().stream()
                    .filter(loc -> loc.getParentLocation() == null && loc.getLocationType() == com.erp.shared.enums.LocationType.WAREHOUSE)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Main warehouse not found"));
            entity.setCurrentAssignedLocationId(mainWarehouse.getId());
        } else {
            // It might already be at the top, or we need to find the main warehouse.
            Location mainWarehouse = locationRepository.findAll().stream()
                    .filter(loc -> loc.getParentLocation() == null && loc.getLocationType() == com.erp.shared.enums.LocationType.WAREHOUSE)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Main warehouse not found"));
            entity.setCurrentAssignedLocationId(mainWarehouse.getId());
        }

        entity.setStatus(ProductAdditionRequestStatus.FORWARDED);
        entity = repository.save(entity);
        return mapToDto(entity);
    }

    @Override
    @Transactional
    public ProductAdditionRequestDTO approveRequest(Long id, UUID approvingLocationId, UUID productId) {
        ProductAdditionRequest entity = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ProductAdditionRequest not found"));

        Location approvingLocation = locationRepository.findById(approvingLocationId)
                .orElseThrow(() -> new RuntimeException("Approving location not found"));

        // Security check
        if (approvingLocation.getParentLocation() != null && !Boolean.TRUE.equals(approvingLocation.getIsDirectToMain())) {
            throw new RuntimeException("Only the Main Warehouse can approve Product Addition Requests");
        }

        entity.setResolvedProductId(productId);
        entity.setStatus(ProductAdditionRequestStatus.APPROVED);
        entity = repository.save(entity);

        // Resolve missing log if exists
        if (entity.getMissingLogId() != null) {
            MissingProductLog log = missingLogRepository.findById(entity.getMissingLogId().intValue()).orElse(null);
            if (log != null) {
                log.setStatus("RESOLVED");
                missingLogRepository.save(log);
            }
        }

        return mapToDto(entity);
    }

    @Override
    @Transactional
    public ProductAdditionRequestDTO evaluateRequest(Long requestId, UUID approvingLocationId,
                                                     CreateProductRequest productRequest) {
        ProductDto created = productService.createProduct(productRequest);
        return approveRequest(requestId, approvingLocationId, created.id());
    }

    @Override
    public List<ProductAdditionRequestDTO> getRequestsByAssignedLocation(UUID locationId) {
        return repository.findByCurrentAssignedLocationId(locationId)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private ProductAdditionRequestDTO mapToDto(ProductAdditionRequest entity) {
        ProductAdditionRequestDTO dto = new ProductAdditionRequestDTO();
        dto.setId(entity.getId());
        dto.setMissingLogId(entity.getMissingLogId());
        dto.setRequestedName(entity.getRequestedName());
        dto.setDescription(entity.getDescription());
        dto.setRequestingLocationId(entity.getRequestingLocationId());
        
        Location reqLoc = locationRepository.findById(entity.getRequestingLocationId()).orElse(null);
        if (reqLoc != null) dto.setRequestingLocationName(reqLoc.getLocationName());
        
        dto.setCurrentAssignedLocationId(entity.getCurrentAssignedLocationId());
        dto.setResolvedProductId(entity.getResolvedProductId());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}
