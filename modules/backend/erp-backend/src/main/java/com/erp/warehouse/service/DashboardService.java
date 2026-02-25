package com.erp.warehouse.service;

import com.erp.warehouse.dto.DashboardResponse;
import com.erp.warehouse.dto.DashboardResponse.*;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.NodeStockRepository;
import com.erp.warehouse.repo.StockRequestRepository;
import com.erp.warehouse.repo.WarehouseTransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final GoodsReceiptRepository receiptRepo;
    private final WarehouseTransferRepository transferRepo;
    private final StockRequestRepository requestRepo;
    private final NodeStockRepository nodeStockRepo;

    public DashboardService(GoodsReceiptRepository receiptRepo,
                            WarehouseTransferRepository transferRepo,
                            StockRequestRepository requestRepo,
                            NodeStockRepository nodeStockRepo) {
        this.receiptRepo = receiptRepo;
        this.transferRepo = transferRepo;
        this.requestRepo = requestRepo;
        this.nodeStockRepo = nodeStockRepo;
    }

    public DashboardResponse getDashboard() {
        ReceiptStats receipts = new ReceiptStats(
                receiptRepo.count(),
                receiptRepo.countByStatus(GoodsReceiptStatus.BLOCKED),
                receiptRepo.countByStatus(GoodsReceiptStatus.RELEASED),
                receiptRepo.countByStatus(GoodsReceiptStatus.REJECTED)
        );

        TransferStats transfers = new TransferStats(
                transferRepo.countByStatus(TransferStatus.IN_TRANSIT),
                transferRepo.countByStatus(TransferStatus.COMPLETED)
        );

        StockRequestStats stockRequests = new StockRequestStats(
                requestRepo.countByStatus(StockRequestStatus.PENDING),
                requestRepo.countByStatus(StockRequestStatus.FULFILLED),
                requestRepo.countByStatus(StockRequestStatus.REDIRECTED),
                requestRepo.countByStatus(StockRequestStatus.ESCALATED)
        );

        long lowStockCount = nodeStockRepo.countLowStockProducts();

        return new DashboardResponse(receipts, transfers, stockRequests, lowStockCount);
    }
}
