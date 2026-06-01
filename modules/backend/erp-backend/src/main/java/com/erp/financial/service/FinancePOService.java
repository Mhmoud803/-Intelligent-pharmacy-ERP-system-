package com.erp.financial.service;

import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.service.po.PurchaseOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FinancePOService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderService purchaseOrderService;

    public FinancePOService(PurchaseOrderRepository purchaseOrderRepository, PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderService = purchaseOrderService;
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getPendingPOs() {
        return purchaseOrderRepository.findByStatus(PurchaseOrderStatus.PENDING_FINANCE_APPROVAL)
                .stream()
                .map(po -> purchaseOrderService.getPurchaseOrderById(po.getPoId())) // Re-use the detailed mapping from PO Service
                .collect(Collectors.toList());
    }

    @Transactional
    public void approvePOPayment(Long poId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new RuntimeException("Purchase Order not found: " + poId));

        if (po.getStatus() != PurchaseOrderStatus.PENDING_FINANCE_APPROVAL) {
            throw new IllegalStateException("PO is not pending finance approval");
        }

        po.setStatus(PurchaseOrderStatus.READY_FOR_RECEIVING);
        purchaseOrderRepository.save(po);
    }
}
