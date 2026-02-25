package com.erp.warehouse.mapper;

import com.erp.warehouse.domain.TransferItem;
import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.dto.TransferItemResponse;
import com.erp.warehouse.dto.TransferResponse;

import java.util.Collections;
import java.util.List;

public final class TransferMapper {

    private TransferMapper() {}

    public static TransferResponse toResponse(WarehouseTransfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getSourceWarehouse().getId(),
                transfer.getSourceWarehouse().getName(),
                transfer.getDestinationWarehouse().getId(),
                transfer.getDestinationWarehouse().getName(),
                transfer.getTransferDate(),
                transfer.getTotalQuantity(),
                transfer.getStatus().name(),
                toItemResponses(transfer.getItems())
        );
    }

    public static List<TransferResponse> toResponseList(List<WarehouseTransfer> transfers) {
        return transfers.stream().map(TransferMapper::toResponse).toList();
    }

    public static TransferItemResponse toItemResponse(TransferItem item) {
        return new TransferItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getBatchNumber(),
                item.getQuantity()
        );
    }

    private static List<TransferItemResponse> toItemResponses(List<TransferItem> items) {
        if (items == null) return Collections.emptyList();
        return items.stream().map(TransferMapper::toItemResponse).toList();
    }
}
