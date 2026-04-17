package com.erp.warehouse.dto;

public record DashboardResponse(
        ReceiptStats receipts,
        TransferStats transfers,
        StockRequestStats stockRequests,
        long lowStockCount
) {
    public record ReceiptStats(long total, long blocked, long released, long rejected) {}
    public record TransferStats(long inTransit, long completed) {}
    public record StockRequestStats(long pending, long fulfilled, long redirected, long escalated) {}
}
