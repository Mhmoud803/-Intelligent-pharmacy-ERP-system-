package com.erp.warehouse.controller;

import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.dto.*;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.mapper.TransferMapper;
import com.erp.warehouse.service.TransferService;
import com.erp.warehouse.service.TransferService.TransferItemInput;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/transfers")
@CrossOrigin(origins = "*")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(
            @Valid @RequestBody CreateTransferRequest request) {

        List<TransferItemInput> itemInputs = request.items().stream()
                .map(item -> new TransferItemInput(
                        item.productId(),
                        item.quantity(),
                        item.batchNumber()))
                .toList();

        WarehouseTransfer transfer = transferService.createTransfer(
                request.sourceWarehouseId(),
                request.destinationWarehouseId(),
                itemInputs);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransferMapper.toResponse(transfer));
    }

    @PostMapping("/{id}/dispatch")
    public ResponseEntity<TransferResponse> dispatchTransfer(@PathVariable Long id) {
        WarehouseTransfer transfer = transferService.dispatchTransfer(id);
        return ResponseEntity.ok(TransferMapper.toResponse(transfer));
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<TransferResponse> receiveTransfer(@PathVariable Long id) {
        WarehouseTransfer transfer = transferService.receiveTransfer(id);
        return ResponseEntity.ok(TransferMapper.toResponse(transfer));
    }

    @GetMapping
    public ResponseEntity<List<TransferResponse>> listTransfers(
            @RequestParam(value = "status", required = false) TransferStatus status,
            @RequestParam(value = "sourceWarehouseId", required = false) Long sourceWarehouseId,
            @RequestParam(value = "destinationWarehouseId", required = false) Long destinationWarehouseId,
            @RequestParam(value = "locationId", required = false) UUID locationId) {

        List<WarehouseTransfer> transfers;

        if (status != null) {
            transfers = transferService.getByStatus(status);
        } else if (sourceWarehouseId != null) {
            transfers = transferService.getBySourceWarehouse(sourceWarehouseId);
        } else if (destinationWarehouseId != null) {
            transfers = transferService.getByDestinationWarehouse(destinationWarehouseId);
        } else {
            transfers = transferService.getAll();
        }

        if (status != null && sourceWarehouseId != null) {
            transfers = transfers.stream()
                    .filter(t -> t.getSourceWarehouse().getId().equals(sourceWarehouseId))
                    .toList();
        }
        if (status != null && destinationWarehouseId != null) {
            transfers = transfers.stream()
                    .filter(t -> t.getDestinationWarehouse().getId().equals(destinationWarehouseId))
                    .toList();
        }
        if (locationId != null) {
            transfers = transfers.stream()
                    .filter(t -> locationId.equals(t.getSourceWarehouse().getLocationId()) || 
                                 locationId.equals(t.getDestinationWarehouse().getLocationId()))
                    .toList();
        }

        return ResponseEntity.ok(TransferMapper.toResponseList(transfers));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferResponse> getTransfer(@PathVariable Long id) {
        WarehouseTransfer transfer = transferService.getById(id);
        return ResponseEntity.ok(TransferMapper.toResponse(transfer));
    }
}
