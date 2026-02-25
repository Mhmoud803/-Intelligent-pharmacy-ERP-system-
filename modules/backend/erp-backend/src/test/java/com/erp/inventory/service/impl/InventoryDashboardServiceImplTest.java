package com.erp.inventory.service.impl;

import com.erp.inventory.dto.InventoryDashboardDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.LowStockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryDashboardServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private LowStockService lowStockService;

    @InjectMocks
    private InventoryDashboardServiceImpl dashboardService;

    @Test
    void getDashboardStats_aggregatesCountsAndValue() {
        when(productRepository.count()).thenReturn(50L);
        when(lowStockService.getLowStockProducts(null, null, null))
                .thenReturn(List.of(
                        new LowStockProductDto(1, "P", "SKU", null, null, null, null, 1, 10, 10, null, null, false)));
        when(batchRepository.countByExpiryDateBetween(any(LocalDate.class), any(LocalDate.class))).thenReturn(3L);
        when(batchRepository.totalInventoryValue()).thenReturn(100_000L);

        InventoryDashboardDto result = dashboardService.getDashboardStats(90);

        assertThat(result.totalProducts()).isEqualTo(50L);
        assertThat(result.lowStockCount()).isEqualTo(1);
        assertThat(result.nearExpiryCount()).isEqualTo(3L);
        assertThat(result.totalInventoryValue()).isEqualTo(100_000L);
    }

    @Test
    void getDashboardStats_returnsZeroLowStockWhenLowStockServiceThrows() {
        when(productRepository.count()).thenReturn(10L);
        when(lowStockService.getLowStockProducts(null, null, null)).thenThrow(new RuntimeException("DB"));
        when(batchRepository.countByExpiryDateBetween(any(LocalDate.class), any(LocalDate.class))).thenReturn(0L);
        when(batchRepository.totalInventoryValue()).thenReturn(0L);

        InventoryDashboardDto result = dashboardService.getDashboardStats(30);

        assertThat(result.lowStockCount()).isEqualTo(0);
        assertThat(result.totalProducts()).isEqualTo(10L);
    }
}
