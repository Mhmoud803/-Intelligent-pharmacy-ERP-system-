package com.erp.inventory.service.impl;

import com.erp.inventory.dto.DeficiencyReportDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.NearExpiryBatchDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.service.LowStockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeficiencyReportServiceImplTest {

    @Mock
    private LowStockService lowStockService;

    @Mock
    private BatchRepository batchRepository;

    @InjectMocks
    private DeficiencyReportServiceImpl deficiencyReportService;

    @Test
    void generateReport_returnsLowStockAndNearExpiry() {
        UUID productId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID batchId = UUID.randomUUID();

        List<LowStockProductDto> lowStock = List.of(
                new LowStockProductDto(productId, "P1", "SKU", null, null, locationId, null, 2, 10, 10, null, null, false));
        when(lowStockService.getLowStockProducts(null, null, locationId)).thenReturn(lowStock);
        Batch batch = new Batch();
        batch.setId(batchId);
        batch.setBatchNumber("B-001");
        batch.setExpiryDate(LocalDate.now().plusDays(30));
        
        Product p = new Product();
        p.setId(productId);
        p.setName("P1");
        batch.setProduct(p);
        when(batchRepository.findByLocationIdAndExpiryDateBetween(any(UUID.class), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(batch));

        DeficiencyReportDto result = deficiencyReportService.generateReport(locationId, 90);

        assertThat(result.lowStockProducts()).hasSize(1);
        assertThat(result.lowStockProducts().get(0).productId()).isEqualTo(productId);
        assertThat(result.nearExpiryBatches()).hasSize(1);
        NearExpiryBatchDto ne = result.nearExpiryBatches().get(0);
        assertThat(ne.batchId()).isEqualTo(batchId);
        assertThat(ne.productName()).isEqualTo("P1");
        assertThat(ne.batchNumber()).isEqualTo("B-001");
        assertThat(result.generatedAt()).isNotNull();
    }

    @Test
    void generateReport_returnsEmptyLowStockWhenServiceThrows() {
        UUID locationId = UUID.randomUUID();
        when(lowStockService.getLowStockProducts(null, null, locationId)).thenThrow(new RuntimeException("SQL"));
        when(batchRepository.findByLocationIdAndExpiryDateBetween(any(UUID.class), any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of());

        DeficiencyReportDto result = deficiencyReportService.generateReport(locationId, 30);

        assertThat(result.lowStockProducts()).isEmpty();
        assertThat(result.nearExpiryBatches()).isEmpty();
    }
}
