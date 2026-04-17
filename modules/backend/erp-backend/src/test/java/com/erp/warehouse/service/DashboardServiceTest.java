package com.erp.warehouse.service;

import com.erp.warehouse.dto.DashboardResponse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.NodeStockRepository;
import com.erp.warehouse.repo.StockRequestRepository;
import com.erp.warehouse.repo.WarehouseTransferRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DashboardService}.
 *
 * The dashboard aggregates counts across four repositories into a single
 * {@link DashboardResponse} DTO. These tests verify that each KPI field
 * is populated from the correct source call, with no cross-wiring.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DashboardService")
class DashboardServiceTest {

    @Mock private GoodsReceiptRepository receiptRepo;
    @Mock private WarehouseTransferRepository transferRepo;
    @Mock private StockRequestRepository requestRepo;
    @Mock private NodeStockRepository nodeStockRepo;

    @InjectMocks private DashboardService service;

    @Test
    @DisplayName("aggregates all KPIs correctly from the four repositories")
    void aggregatesKpisCorrectly() {
        // Receipts
        when(receiptRepo.count()).thenReturn(42L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.BLOCKED)).thenReturn(5L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.RELEASED)).thenReturn(30L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.REJECTED)).thenReturn(2L);

        // Transfers
        when(transferRepo.countByStatus(TransferStatus.IN_TRANSIT)).thenReturn(3L);
        when(transferRepo.countByStatus(TransferStatus.COMPLETED)).thenReturn(17L);

        // Stock requests
        when(requestRepo.countByStatus(StockRequestStatus.PENDING)).thenReturn(4L);
        when(requestRepo.countByStatus(StockRequestStatus.FULFILLED)).thenReturn(25L);
        when(requestRepo.countByStatus(StockRequestStatus.REDIRECTED)).thenReturn(6L);
        when(requestRepo.countByStatus(StockRequestStatus.ESCALATED)).thenReturn(2L);

        // Low stock
        when(nodeStockRepo.countLowStockProducts()).thenReturn(12L);

        DashboardResponse response = service.getDashboard();

        assertThat(response).isNotNull();

        assertThat(response.receipts())
                .isEqualTo(new DashboardResponse.ReceiptStats(42L, 5L, 30L, 2L));

        assertThat(response.transfers())
                .isEqualTo(new DashboardResponse.TransferStats(3L, 17L));

        assertThat(response.stockRequests())
                .isEqualTo(new DashboardResponse.StockRequestStats(4L, 25L, 6L, 2L));

        assertThat(response.lowStockCount()).isEqualTo(12L);
    }

    @Test
    @DisplayName("does not miss the PENDING receipts bucket")
    void receiptsTotalIsTotalNotSumOfKnownStatuses() {
        // Simulate a scenario where some receipts are PENDING (not in the DTO as its own field).
        // total=100 but blocked+released+rejected = 60, leaving 40 PENDING.
        when(receiptRepo.count()).thenReturn(100L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.BLOCKED)).thenReturn(10L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.RELEASED)).thenReturn(40L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.REJECTED)).thenReturn(10L);

        when(transferRepo.countByStatus(TransferStatus.IN_TRANSIT)).thenReturn(0L);
        when(transferRepo.countByStatus(TransferStatus.COMPLETED)).thenReturn(0L);

        when(requestRepo.countByStatus(StockRequestStatus.PENDING)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.FULFILLED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.REDIRECTED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.ESCALATED)).thenReturn(0L);

        when(nodeStockRepo.countLowStockProducts()).thenReturn(0L);

        DashboardResponse response = service.getDashboard();

        assertThat(response.receipts().total())
                .as("total() must reflect the full count, including PENDING receipts not represented separately")
                .isEqualTo(100L);
        assertThat(response.receipts().blocked()
                + response.receipts().released()
                + response.receipts().rejected())
                .as("blocked + released + rejected may be less than total when PENDING receipts exist")
                .isLessThan(response.receipts().total());
    }

    @Test
    @DisplayName("returns zeroed DTO when the database is empty")
    void returnsZeroedDto_whenEmptyDatabase() {
        when(receiptRepo.count()).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.BLOCKED)).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.RELEASED)).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.REJECTED)).thenReturn(0L);

        when(transferRepo.countByStatus(TransferStatus.IN_TRANSIT)).thenReturn(0L);
        when(transferRepo.countByStatus(TransferStatus.COMPLETED)).thenReturn(0L);

        when(requestRepo.countByStatus(StockRequestStatus.PENDING)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.FULFILLED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.REDIRECTED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.ESCALATED)).thenReturn(0L);

        when(nodeStockRepo.countLowStockProducts()).thenReturn(0L);

        DashboardResponse response = service.getDashboard();

        assertThat(response.receipts())
                .isEqualTo(new DashboardResponse.ReceiptStats(0L, 0L, 0L, 0L));
        assertThat(response.transfers())
                .isEqualTo(new DashboardResponse.TransferStats(0L, 0L));
        assertThat(response.stockRequests())
                .isEqualTo(new DashboardResponse.StockRequestStats(0L, 0L, 0L, 0L));
        assertThat(response.lowStockCount()).isZero();
    }

    @Test
    @DisplayName("does not query for TransferStatus.PENDING or CANCELLED (not part of DTO)")
    void doesNotQueryForUnusedTransferStatuses() {
        when(receiptRepo.count()).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.BLOCKED)).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.RELEASED)).thenReturn(0L);
        when(receiptRepo.countByStatus(GoodsReceiptStatus.REJECTED)).thenReturn(0L);
        when(transferRepo.countByStatus(TransferStatus.IN_TRANSIT)).thenReturn(0L);
        when(transferRepo.countByStatus(TransferStatus.COMPLETED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.PENDING)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.FULFILLED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.REDIRECTED)).thenReturn(0L);
        when(requestRepo.countByStatus(StockRequestStatus.ESCALATED)).thenReturn(0L);
        when(nodeStockRepo.countLowStockProducts()).thenReturn(0L);

        service.getDashboard();

        verify(transferRepo).countByStatus(TransferStatus.IN_TRANSIT);
        verify(transferRepo).countByStatus(TransferStatus.COMPLETED);
        verifyNoMoreInteractions(transferRepo);
    }
}
