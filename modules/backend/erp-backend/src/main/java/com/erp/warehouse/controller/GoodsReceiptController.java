package com.erp.warehouse.controller;

import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.dto.*;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.mapper.ReceiptMapper;
import com.erp.warehouse.service.GoodsReceiptService;
import com.erp.warehouse.service.InspectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("warehouseGoodsReceiptController")
@RequestMapping("/api/warehouse/receipts")
@CrossOrigin(origins = "*")
public class GoodsReceiptController {

    private final GoodsReceiptService goodsReceiptService;
    private final InspectionService inspectionService;

    public GoodsReceiptController(GoodsReceiptService goodsReceiptService,
                                  InspectionService inspectionService) {
        this.goodsReceiptService = goodsReceiptService;
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public ResponseEntity<ReceiptResponse> createReceipt(
            @Valid @RequestBody CreateReceiptRequest request) {

        GoodsReceipt receipt = goodsReceiptService.createReceipt(
                request.poId(),
                request.warehouseId(),
                request.createdBy());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ReceiptMapper.toResponse(receipt));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ReceiptResponse> confirmReceipt(@PathVariable Long id) {
        GoodsReceipt receipt = goodsReceiptService.confirmReceipt(id);
        return ResponseEntity.ok(ReceiptMapper.toResponse(receipt));
    }

    @PostMapping("/{id}/inspect")
    public ResponseEntity<InspectionResponse> inspectReceipt(
            @PathVariable Long id,
            @Valid @RequestBody InspectReceiptRequest request) {

        InspectionRecord record = inspectionService.inspectReceipt(
                id,
                request.decision(),
                request.inspectedBy(),
                request.notes());

        return ResponseEntity.ok(ReceiptMapper.toInspectionResponse(record));
    }

    @GetMapping
    public ResponseEntity<List<ReceiptResponse>> listReceipts(
            @RequestParam(value = "status", required = false) GoodsReceiptStatus status,
            @RequestParam(value = "warehouseId", required = false) Long warehouseId) {

        List<GoodsReceipt> receipts;

        if (warehouseId != null && status != null) {
            receipts = goodsReceiptService.getByWarehouse(warehouseId).stream()
                    .filter(r -> r.getStatus() == status)
                    .toList();
        } else if (warehouseId != null) {
            receipts = goodsReceiptService.getByWarehouse(warehouseId);
        } else if (status != null) {
            receipts = goodsReceiptService.getByStatus(status);
        } else {
            receipts = goodsReceiptService.getAll();
        }

        return ResponseEntity.ok(ReceiptMapper.toResponseList(receipts));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReceiptResponse> getReceipt(@PathVariable Long id) {
        GoodsReceipt receipt = goodsReceiptService.getById(id);
        return ResponseEntity.ok(ReceiptMapper.toResponse(receipt));
    }
}
