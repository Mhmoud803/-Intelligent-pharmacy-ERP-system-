package com.erp.warehouse.mapper;

import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.dto.InspectionResponse;
import com.erp.warehouse.dto.ReceiptLineResponse;
import com.erp.warehouse.dto.ReceiptResponse;

import java.util.Collections;
import java.util.List;

public final class ReceiptMapper {

    private ReceiptMapper() {}

    public static ReceiptResponse toResponse(GoodsReceipt receipt) {
        return new ReceiptResponse(
                receipt.getId(),
                receipt.getPurchaseOrder() != null ? receipt.getPurchaseOrder().getPoId() : null,
                receipt.getWarehouse().getId(),
                receipt.getWarehouse().getName(),
                receipt.getSupplier() != null ? receipt.getSupplier().getSupplierId() : null,
                receipt.getSupplier() != null ? receipt.getSupplier().getSupplierName() : null,
                receipt.getStatus().name(),
                receipt.getReceivedAt(),
                receipt.getCreatedAt(),
                receipt.getCreatedBy() != null ? receipt.getCreatedBy().getUserId() : null,
                toLineResponses(receipt.getLines()),
                toInspectionResponses(receipt.getInspections())
        );
    }

    public static List<ReceiptResponse> toResponseList(List<GoodsReceipt> receipts) {
        return receipts.stream().map(ReceiptMapper::toResponse).toList();
    }

    public static ReceiptLineResponse toLineResponse(GoodsReceiptLine line) {
        return new ReceiptLineResponse(
                line.getId(),
                line.getProduct().getId(),
                line.getProduct().getName(),
                line.getOrderedQuantity(),
                line.getQtyReceived(),
                line.getBatchNumber(),
                line.getExpiryDate()
        );
    }

    public static InspectionResponse toInspectionResponse(InspectionRecord record) {
        return new InspectionResponse(
                record.getId(),
                record.getGoodsReceipt().getId(),
                record.getStatus().name(),
                record.getInspectedBy() != null ? record.getInspectedBy().getUserId() : null,
                record.getInspectedAt(),
                record.getNotes()
        );
    }

    private static List<ReceiptLineResponse> toLineResponses(List<GoodsReceiptLine> lines) {
        if (lines == null) return Collections.emptyList();
        return lines.stream().map(ReceiptMapper::toLineResponse).toList();
    }

    private static List<InspectionResponse> toInspectionResponses(List<InspectionRecord> records) {
        if (records == null) return Collections.emptyList();
        return records.stream().map(ReceiptMapper::toInspectionResponse).toList();
    }
}
