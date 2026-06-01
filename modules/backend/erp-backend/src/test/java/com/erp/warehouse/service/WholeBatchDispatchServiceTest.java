package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.warehouse.exception.InsufficientStockException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("WholeBatchDispatchService")
class WholeBatchDispatchServiceTest {

    @Mock private BatchRepository batchRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private ProductRepository productRepository;
    @Mock private StockLevelRepository stockLevelRepository;

    @InjectMocks private WholeBatchDispatchService service;

    @Test
    @DisplayName("dispatches whole FEFO batches until requested quantity is met or exceeded")
    void dispatchWholeBatchesFefo_movesFullBatches() {
        UUID productId = UUID.randomUUID();
        UUID sourceLoc = UUID.randomUUID();
        UUID destLoc = UUID.randomUUID();

        Batch batch1 = batch(productId, sourceLoc, 50, "B-001", LocalDate.now().plusMonths(3));
        Batch batch2 = batch(productId, sourceLoc, 50, "B-002", LocalDate.now().plusMonths(6));

        when(batchRepository.findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(
                productId, sourceLoc, 0)).thenReturn(List.of(batch1, batch2));
        when(locationRepository.getReferenceById(destLoc)).thenReturn(new Location());
        when(batchRepository.calculateTotalValidQuantity(any(), eq(productId))).thenReturn(0);
        when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(any(), any(), eq("AVAILABLE")))
                .thenReturn(Optional.of(stockLevel(productId, sourceLoc)));

        WholeBatchDispatchService.WholeBatchDispatchResult result =
                service.dispatchWholeBatchesFefo(productId, sourceLoc, destLoc, 70);

        assertThat(result.dispatchedQuantity()).isEqualTo(100);
        assertThat(result.batchNumbers()).containsExactly("B-001", "B-002");
        verify(batchRepository, times(2)).save(any(Batch.class));
    }

    @Test
    @DisplayName("throws when no valid batches exist")
    void dispatchWholeBatchesFefo_throwsWhenNoStock() {
        UUID productId = UUID.randomUUID();
        UUID sourceLoc = UUID.randomUUID();
        UUID destLoc = UUID.randomUUID();

        when(batchRepository.findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(
                productId, sourceLoc, 0)).thenReturn(List.of());

        assertThatThrownBy(() -> service.dispatchWholeBatchesFefo(productId, sourceLoc, destLoc, 10))
                .isInstanceOf(InsufficientStockException.class);
    }

    private static Batch batch(UUID productId, UUID locationId, int qty, String number, LocalDate expiry) {
        Batch b = new Batch();
        Product p = new Product();
        p.setId(productId);
        b.setProduct(p);
        Location loc = new Location();
        loc.setId(locationId);
        b.setLocation(loc);
        b.setQuantity(qty);
        b.setBatchNumber(number);
        b.setExpiryDate(expiry);
        return b;
    }

    private static StockLevel stockLevel(UUID productId, UUID locationId) {
        StockLevel sl = new StockLevel();
        Product p = new Product();
        p.setId(productId);
        sl.setProduct(p);
        Location loc = new Location();
        loc.setId(locationId);
        sl.setLocation(loc);
        sl.setStockType("AVAILABLE");
        sl.setOnHandQuantity(0);
        return sl;
    }
}
