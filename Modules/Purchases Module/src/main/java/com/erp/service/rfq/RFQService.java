package com.erp.service.rfq;

import com.erp.dto.rfq.*;
import com.erp.entity.*;
import com.erp.exception.BusinessException;
import com.erp.exception.ResourceNotFoundException;
import com.erp.repository.RFQRepository;
import com.erp.repository.RFQItemRepository;
import com.erp.repository.SupplierRepository;
import com.erp.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RFQService {

    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    @Transactional
    public RFQDTO createRFQ(CreateRFQRequest request) {
        RFQ rfq = new RFQ();
        rfq.setUserId(request.getUserId());
        rfq.setCreatedDate(LocalDate.now());
        rfq.setStatus(RFQStatus.DRAFT);

        // Optional: Link supplier if provided
        if (request.getSupplierId() != null) {
            Supplier supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getSupplierId()));
            rfq.setSupplier(supplier);
        }

        RFQ saved = rfqRepository.save(rfq);
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<RFQDTO> getAllRFQs() {
        return rfqRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RFQDTO getRFQById(Long id) {
        RFQ rfq = rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + id));
        return mapToDTO(rfq);
    }

    @Transactional
    public RFQItemDTO addItemToRFQ(Long rfqId, RFQItemCreateRequest request) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Business Rule: Product cannot be duplicated inside same RFQ
        if (rfqItemRepository.existsByRfq_RfqIdAndProductId(rfqId, request.getProductId().intValue())) {
            throw new BusinessException("Product with ID " + request.getProductId() + 
                    " already exists in this RFQ");
        }

        RFQItem item = new RFQItem();
        item.setRfq(rfq);
        item.setProductId(request.getProductId().intValue());
        item.setQty(request.getQty());

        RFQItem saved = rfqItemRepository.save(item);

        // Business Rule: Status changes to PENDING_APPROVAL after items added
        if (rfq.getStatus() == RFQStatus.DRAFT) {
            rfq.setStatus(RFQStatus.PENDING_APPROVAL);
            rfqRepository.save(rfq);
        }

        return mapItemToDTO(saved);
    }

    @Transactional
    public RFQItemDTO updateRFQItem(Long itemId, RFQItemUpdateRequest request) {
        RFQItem item = rfqItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ item not found with id: " + itemId));

        if (request.getQty() != null) {
            item.setQty(request.getQty());
        }

        RFQItem updated = rfqItemRepository.save(item);
        return mapItemToDTO(updated);
    }

    @Transactional
    public void deleteRFQItem(Long itemId) {
        RFQItem item = rfqItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ item not found with id: " + itemId));
        
        RFQ rfq = item.getRfq();
        rfqItemRepository.delete(item);

        // If no items left, revert to DRAFT status
        List<RFQItem> remainingItems = rfqItemRepository.findByRfq_RfqId(rfq.getRfqId());
        if (remainingItems.isEmpty() && rfq.getStatus() == RFQStatus.PENDING_APPROVAL) {
            rfq.setStatus(RFQStatus.DRAFT);
            rfqRepository.save(rfq);
        }
    }

    @Transactional
    public PODTO convertRFQToPO(Long rfqId) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Business Rule: RFQ must have at least 1 item before conversion to PO
        List<RFQItem> items = rfqItemRepository.findByRfq_RfqId(rfqId);
        if (items.isEmpty()) {
            throw new BusinessException("Cannot convert RFQ to PO. RFQ must have at least one item");
        }

        // Business Rule: Check if already converted
        if (rfq.getStatus() == RFQStatus.CONVERTED) {
            throw new BusinessException("RFQ has already been converted to PO");
        }

        // Create PO
        PurchaseOrder po = new PurchaseOrder();
        po.setRequestedBy(rfq.getUserId().intValue());
        if (rfq.getSupplier() != null) {
            po.setSupplierId(rfq.getSupplier().getSupplierId().intValue());
        }
        po.setOrderDate(LocalDate.now());
        po.setStatus(com.erp.enums.PurchaseOrderStatus.PENDING);
        PurchaseOrder savedPO = purchaseOrderRepository.save(po);

        // Business Rule: Status changes to CONVERTED after PO creation
        rfq.setStatus(RFQStatus.CONVERTED);
        rfqRepository.save(rfq);

        PODTO dto = new PODTO();
        dto.setPoId(savedPO.getPoId());
        dto.setRfqId(rfqId);
        dto.setOrderDate(savedPO.getOrderDate());
        if (savedPO.getSupplierId() != null) {
            dto.setSupplierId(savedPO.getSupplierId().longValue());
        }
        return dto;
    }

    private RFQDTO mapToDTO(RFQ rfq) {
        RFQDTO dto = new RFQDTO();
        dto.setRfqId(rfq.getRfqId());
        dto.setUserId(rfq.getUserId());
        dto.setCreatedDate(rfq.getCreatedDate());
        dto.setStatus(rfq.getStatus().name());

        if (rfq.getSupplier() != null) {
            dto.setSupplierId(rfq.getSupplier().getSupplierId());
            dto.setSupplierName(rfq.getSupplier().getSupplierName());
        }

        // Load items
        List<RFQItem> items = rfqItemRepository.findByRfq_RfqId(rfq.getRfqId());
        dto.setItems(items.stream()
                .map(this::mapItemToDTO)
                .collect(Collectors.toList()));

        return dto;
    }

    private RFQItemDTO mapItemToDTO(RFQItem item) {
        RFQItemDTO dto = new RFQItemDTO();
        dto.setRfqItemId(item.getRfqItemId());
        dto.setRfqId(item.getRfq().getRfqId());
        dto.setProductId(item.getProductId().longValue());
        dto.setQty(item.getQty());
        return dto;
    }
}

