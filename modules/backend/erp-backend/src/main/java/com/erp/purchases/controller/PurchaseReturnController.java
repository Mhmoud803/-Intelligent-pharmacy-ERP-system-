package com.erp.purchases.controller;

import com.erp.purchases.dto.CreatePurchaseReturnRequest;
import com.erp.purchases.dto.PurchaseReturnDTO;
import com.erp.purchases.service.PurchaseReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases/returns")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PURCHASES_OFFICER', 'GENERAL_MANAGER', 'ADMIN')")
public class PurchaseReturnController {

    private final PurchaseReturnService purchaseReturnService;

    @PostMapping
    public ResponseEntity<PurchaseReturnDTO> createReturn(@RequestBody CreatePurchaseReturnRequest request) {
        return ResponseEntity.ok(purchaseReturnService.createPurchaseReturn(request));
    }

    @GetMapping
    public ResponseEntity<List<PurchaseReturnDTO>> getAllReturns() {
        return ResponseEntity.ok(purchaseReturnService.getAllReturns());
    }
}
