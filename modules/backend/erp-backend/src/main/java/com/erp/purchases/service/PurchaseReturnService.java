package com.erp.purchases.service;

import com.erp.purchases.dto.CreatePurchaseReturnRequest;
import com.erp.purchases.dto.PurchaseReturnDTO;
import com.erp.purchases.entity.PurchaseReturn;
import com.erp.purchases.entity.PurchaseReturnItem;
import com.erp.purchases.repository.PurchaseReturnRepository;
import com.erp.warehouse.service.WarehouseInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseReturnService {

    private final PurchaseReturnRepository purchaseReturnRepository;
    private final WarehouseInventoryService warehouseInventoryService;

    @Transactional
    public PurchaseReturnDTO createPurchaseReturn(CreatePurchaseReturnRequest request) {
        PurchaseReturn pr = new PurchaseReturn();
        pr.setPoId(request.getPoId());
        pr.setGrId(request.getGrId());
        pr.setSupplierId(request.getSupplierId());
        pr.setReason(request.getReason());
        pr.setReturnDate(LocalDate.now());
        pr.setStatus("COMPLETED");

        for (CreatePurchaseReturnRequest.PurchaseReturnItemRequest itemReq : request.getItems()) {
            PurchaseReturnItem item = new PurchaseReturnItem();
            item.setProductId(itemReq.getProductId());
            item.setLocationId(itemReq.getLocationId());
            item.setQuantity(itemReq.getQuantity());
            pr.getItems().add(item);

            // Decrease inventory
            warehouseInventoryService.decreaseAvailableStockByLocation(
                    itemReq.getProductId(),
                    itemReq.getQuantity(),
                    itemReq.getLocationId()
            );
        }

        PurchaseReturn saved = purchaseReturnRepository.save(pr);
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<PurchaseReturnDTO> getAllReturns() {
        return purchaseReturnRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private PurchaseReturnDTO mapToDTO(PurchaseReturn pr) {
        PurchaseReturnDTO dto = new PurchaseReturnDTO();
        dto.setId(pr.getId());
        dto.setPoId(pr.getPoId());
        dto.setGrId(pr.getGrId());
        dto.setSupplierId(pr.getSupplierId());
        dto.setReturnDate(pr.getReturnDate());
        dto.setReason(pr.getReason());
        dto.setStatus(pr.getStatus());

        List<PurchaseReturnDTO.PurchaseReturnItemDTO> itemDTOs = pr.getItems().stream().map(item -> {
            PurchaseReturnDTO.PurchaseReturnItemDTO itemDTO = new PurchaseReturnDTO.PurchaseReturnItemDTO();
            itemDTO.setId(item.getId());
            itemDTO.setProductId(item.getProductId());
            itemDTO.setLocationId(item.getLocationId());
            itemDTO.setQuantity(item.getQuantity());
            return itemDTO;
        }).collect(Collectors.toList());

        dto.setItems(itemDTOs);
        return dto;
    }
}
