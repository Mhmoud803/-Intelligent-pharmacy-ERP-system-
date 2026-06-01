package com.erp.inventory.service;

import com.erp.inventory.dto.CreateProductAdditionRequest;
import com.erp.inventory.dto.ProductAdditionRequestDTO;

import java.util.List;
import java.util.UUID;

public interface ProductAdditionRequestService {
    ProductAdditionRequestDTO createRequest(CreateProductAdditionRequest request);
    ProductAdditionRequestDTO forwardRequest(Long id, UUID forwardingLocationId);
    ProductAdditionRequestDTO approveRequest(Long id, UUID approvingLocationId, UUID productId);
    List<ProductAdditionRequestDTO> getRequestsByAssignedLocation(UUID locationId);
}
