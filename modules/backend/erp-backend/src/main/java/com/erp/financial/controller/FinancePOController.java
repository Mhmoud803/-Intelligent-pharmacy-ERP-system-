package com.erp.financial.controller;

import com.erp.financial.service.FinancePOService;
import com.erp.purchases.dto.po.PurchaseOrderDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/finance/pos")
@CrossOrigin(origins = "*")
public class FinancePOController {

    private final FinancePOService financePOService;

    public FinancePOController(FinancePOService financePOService) {
        this.financePOService = financePOService;
    }

    @GetMapping("/pending-approval")
    public List<PurchaseOrderDTO> getPendingPOs() {
        return financePOService.getPendingPOs();
    }

    @PostMapping("/{poId}/approve")
    public ResponseEntity<Void> approvePOPayment(@PathVariable Long poId) {
        financePOService.approvePOPayment(poId);
        return ResponseEntity.ok().build();
    }
}
