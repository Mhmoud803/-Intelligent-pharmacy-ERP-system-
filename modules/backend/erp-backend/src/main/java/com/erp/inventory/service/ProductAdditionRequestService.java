package com.erp.inventory.service;

import com.erp.inventory.dto.CreateProductAdditionRequest;
import com.erp.inventory.dto.CreateProductRequest;
import com.erp.inventory.dto.ProductAdditionRequestDTO;

import java.util.List;
import java.util.UUID;

public interface ProductAdditionRequestService {
    ProductAdditionRequestDTO createRequest(CreateProductAdditionRequest request);
    ProductAdditionRequestDTO forwardRequest(Long id, UUID forwardingLocationId);
    ProductAdditionRequestDTO approveRequest(Long id, UUID approvingLocationId, UUID productId);

    ProductAdditionRequestDTO evaluateRequest(Long requestId, UUID approvingLocationId, CreateProductRequest product);

    List<ProductAdditionRequestDTO> getRequestsByAssignedLocation(UUID locationId);
}
