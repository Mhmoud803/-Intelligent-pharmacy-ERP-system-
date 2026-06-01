package com.erp.inventory.service.impl;

import com.erp.inventory.dto.InventoryAlertDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.InventoryAlert;
import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.InventoryAlertRepository;
import com.erp.inventory.service.LowStockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryAlertServiceImplTest {

    @Mock
    private InventoryAlertRepository alertRepository;

    @Mock
    private LowStockService lowStockService;

    @Mock
    private BatchRepository batchRepository;

    @InjectMocks
    private InventoryAlertServiceImpl alertService;

    private UUID productId = UUID.randomUUID();
    private UUID batchId = UUID.randomUUID();

    private UUID alertId = UUID.randomUUID();

    private UUID locationId = UUID.randomUUID();

    @Test
    void getAlerts_returnsAllWhenUnreadOnlyFalse() {
        InventoryAlert a = new InventoryAlert();
        a.setId(alertId);
        a.setAlertType("LOW_STOCK");
        a.setProductId(productId);
        a.setMessage("Low stock");
        a.setReadFlag(false);
        a.setCreatedAt(Instant.now());
        when(alertRepository.findByLocationIdOrderByCreatedAtDesc(locationId, PageRequest.of(0, 500))).thenReturn(List.of(a));

        List<InventoryAlertDto> result = alertService.getAlerts(locationId, false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).alertType()).isEqualTo("LOW_STOCK");
        assertThat(result.get(0).productId()).isEqualTo(productId);
    }

    @Test
    void getAlerts_returnsOnlyUnreadWhenUnreadOnlyTrue() {
        when(alertRepository.findByLocationIdAndReadFlagFalseOrderByCreatedAtDesc(locationId)).thenReturn(List.of());

        List<InventoryAlertDto> result = alertService.getAlerts(locationId, true);

        assertThat(result).isEmpty();
    }

    @Test
    void refreshAlerts_deletesAllThenCreatesLowStockAndNearExpiry() {
        when(lowStockService.getLowStockProducts(null, null, locationId)).thenReturn(List.of(
                new LowStockProductDto(productId, "P", "SKU", null, null, null, null, 2, 10, 10, null, null, false)));
        Batch batch = new Batch();
        batch.setId(batchId);
        batch.setBatchNumber("B-1");
        batch.setExpiryDate(LocalDate.now().plusDays(14));
        Product p = new Product();
        p.setId(productId);
        p.setName("P");
        batch.setProduct(p);
        when(batchRepository.findByLocationIdAndExpiryDateBetween(any(UUID.class), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(batch));

        alertService.refreshAlerts(locationId, 90);

        verify(alertRepository).deleteAll(any(Iterable.class));
        verify(alertRepository, org.mockito.Mockito.times(2)).save(any(InventoryAlert.class));
    }

    @Test
    void markAsRead_setsReadFlagWhenAlertExists() {
        InventoryAlert a = new InventoryAlert();
        a.setId(alertId);
        a.setReadFlag(false);
        when(alertRepository.findById(alertId)).thenReturn(Optional.of(a));

        alertService.markAsRead(alertId);

        verify(alertRepository).save(a);
        assertThat(a.getReadFlag()).isTrue();
    }

    @Test
    void markAsRead_doesNothingWhenAlertMissing() {
        UUID missingId = UUID.randomUUID();
        when(alertRepository.findById(missingId)).thenReturn(Optional.empty());

        alertService.markAsRead(missingId);

        verify(alertRepository).findById(missingId);
    }
}
