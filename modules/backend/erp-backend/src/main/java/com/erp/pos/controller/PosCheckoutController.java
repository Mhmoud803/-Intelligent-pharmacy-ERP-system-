package com.erp.pos.controller;

import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.ReceiptResponseDTO;
import com.erp.pos.service.PosCheckoutService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pos/checkout")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class PosCheckoutController {

    private final PosCheckoutService posCheckoutService;

    @PostMapping
    public ResponseEntity<ReceiptResponseDTO> checkout(@Valid @RequestBody CartDTO cart) {
        ReceiptResponseDTO receipt = posCheckoutService.checkout(cart);
        return ResponseEntity.ok(receipt);
    }
}
