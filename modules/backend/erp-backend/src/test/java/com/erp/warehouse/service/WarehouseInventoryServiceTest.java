package com.erp.warehouse.service;

import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.exception.InsufficientStockException;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link WarehouseInventoryService}.
 *
 * The service is a bridge between the warehouse module and the inventory
 * {@code StockLevel} table. Stock is keyed by (productId, locationId, stockType)
 * with stockType being one of {@code "AVAILABLE"} or {@code "BLOCKED"}.
 *
 * Each warehouse must declare a {@code locationId} — the service refuses to
 * operate on a warehouse whose {@code locationId} is {@code null}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WarehouseInventoryService")
class WarehouseInventoryServiceTest {

    private static final String AVAILABLE = "AVAILABLE";
    private static final String BLOCKED = "BLOCKED";

    @Mock private StockLevelRepository stockLevelRepository;
    @Mock private ProductRepository productRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private WarehouseRepository warehouseRepository;

    @InjectMocks private WarehouseInventoryService service;

    private Warehouse warehouse;
    private Product product;
    private Location location;
    private UUID productId = UUID.randomUUID();
    private UUID locationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main");
        warehouse.setLocationId(locationId);

        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol");

        location = new Location();
        location.setId(locationId);
    }

    private StockLevel stockLevel(String stockType, int onHand) {
        StockLevel sl = new StockLevel();
        sl.setProduct(product);
        sl.setLocation(location);
        sl.setStockType(stockType);
        sl.setOnHandQuantity(onHand);
        return sl;
    }

    // ════════════════════════════════════════════════════════
    //  resolveLocationId (exercised transitively)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Warehouse → Location resolution")
    class LocationResolution {

        @Test
        @DisplayName("throws WarehouseNotFoundException when warehouse is missing")
        void throws_whenWarehouseMissing() {
            when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getAvailableStock(productId, 99L))
                    .isInstanceOf(WarehouseNotFoundException.class)
                    .hasMessageContaining("99");

            verify(stockLevelRepository, never())
                    .findByProductIdAndLocationIdAndStockType(any(), any(), any());
        }

        @Test
        @DisplayName("throws IllegalStateException when warehouse has no locationId")
        void throws_whenWarehouseHasNoLocationId() {
            warehouse.setLocationId(null);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));

            assertThatThrownBy(() -> service.getAvailableStock(productId, 1L))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no associated location");
        }
    }

    // ════════════════════════════════════════════════════════
    //  getAvailableStock
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getAvailableStock")
    class GetAvailable {

        @Test
        @DisplayName("returns the on-hand AVAILABLE quantity when row exists")
        void returnsOnHandQuantity() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.of(stockLevel(AVAILABLE, 75)));

            int available = service.getAvailableStock(productId, 1L);

            assertThat(available).isEqualTo(75);
        }

        @Test
        @DisplayName("returns 0 when no AVAILABLE row exists for the product/location")
        void returnsZero_whenNoRow() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.empty());

            int available = service.getAvailableStock(productId, 1L);

            assertThat(available).isZero();
        }
    }

    // ════════════════════════════════════════════════════════
    //  blockStock
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("blockStock (goods receipt confirmation)")
    class BlockStock {

        @Test
        @DisplayName("creates a BLOCKED row from zero when none exists")
        void createsBlockedRow_whenNoneExists() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.empty());
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));

            service.blockStock(productId, 50, 1L);

            ArgumentCaptor<StockLevel> captor = ArgumentCaptor.forClass(StockLevel.class);
            verify(stockLevelRepository).save(captor.capture());
            StockLevel saved = captor.getValue();

            assertThat(saved.getStockType()).isEqualTo(BLOCKED);
            assertThat(saved.getOnHandQuantity()).isEqualTo(50);
            assertThat(saved.getProduct()).isSameAs(product);
            assertThat(saved.getLocation()).isSameAs(location);
        }

        @Test
        @DisplayName("adds to the existing BLOCKED row when one exists")
        void addsToExistingBlockedRow() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            StockLevel existing = stockLevel(BLOCKED, 100);
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(existing));

            service.blockStock(productId, 30, 1L);

            assertThat(existing.getOnHandQuantity()).isEqualTo(130);
            verify(stockLevelRepository).save(existing);
            verify(productRepository, never()).findById(any());
            verify(locationRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws NotFoundException when creating and product is missing")
        void throws_whenProductMissing() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.empty());
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.blockStock(productId, 50, 1L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Product");

            verify(stockLevelRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when creating and location is missing")
        void throws_whenLocationMissing() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.empty());
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.blockStock(productId, 50, 1L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Location");
        }
    }

    // ════════════════════════════════════════════════════════
    //  releaseBlockedStock  (inspection PASSED)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("releaseBlockedStock (inspection PASSED)")
    class ReleaseBlockedStock {

        @Test
        @DisplayName("moves quantity from BLOCKED to AVAILABLE, creating AVAILABLE row if needed")
        void movesFromBlockedToAvailable_creatingNewRow() {
            StockLevel blocked = stockLevel(BLOCKED, 50);

            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(blocked));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.empty());
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));

            service.releaseBlockedStock(productId, 30, 1L);

            assertThat(blocked.getOnHandQuantity())
                    .as("BLOCKED quantity should decrease by 30")
                    .isEqualTo(20);

            ArgumentCaptor<StockLevel> captor = ArgumentCaptor.forClass(StockLevel.class);
            verify(stockLevelRepository, org.mockito.Mockito.times(2)).save(captor.capture());

            StockLevel newAvailable = captor.getAllValues().stream()
                    .filter(sl -> AVAILABLE.equals(sl.getStockType()))
                    .findFirst()
                    .orElseThrow();
            assertThat(newAvailable.getOnHandQuantity()).isEqualTo(30);
        }

        @Test
        @DisplayName("adds to an existing AVAILABLE row when one exists")
        void addsToExistingAvailable() {
            StockLevel blocked = stockLevel(BLOCKED, 50);
            StockLevel available = stockLevel(AVAILABLE, 100);

            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(blocked));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.of(available));

            service.releaseBlockedStock(productId, 30, 1L);

            assertThat(blocked.getOnHandQuantity()).isEqualTo(20);
            assertThat(available.getOnHandQuantity()).isEqualTo(130);
            verify(productRepository, never()).findById(any());
            verify(locationRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws NotFoundException when no BLOCKED row exists")
        void throws_whenNoBlockedRow() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.releaseBlockedStock(productId, 30, 1L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("BLOCKED");
        }

        @Test
        @DisplayName("throws InsufficientStockException when released qty exceeds blocked qty")
        void throws_whenNotEnoughBlocked() {
            StockLevel blocked = stockLevel(BLOCKED, 10);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(blocked));

            assertThatThrownBy(() -> service.releaseBlockedStock(productId, 30, 1L))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessageContaining("blocked")
                    .hasMessageContaining("required 30")
                    .hasMessageContaining("on hand 10");

            assertThat(blocked.getOnHandQuantity())
                    .as("BLOCKED quantity must not be mutated when release fails")
                    .isEqualTo(10);
            verify(stockLevelRepository, never()).save(any());
        }
    }

    // ════════════════════════════════════════════════════════
    //  removeBlockedStock (inspection FAILED)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("removeBlockedStock (inspection FAILED)")
    class RemoveBlockedStock {

        @Test
        @DisplayName("decrements BLOCKED without touching AVAILABLE")
        void decrementsBlocked() {
            StockLevel blocked = stockLevel(BLOCKED, 50);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(blocked));

            service.removeBlockedStock(productId, 20, 1L);

            assertThat(blocked.getOnHandQuantity()).isEqualTo(30);
            verify(stockLevelRepository).save(blocked);
            verify(stockLevelRepository, never())
                    .findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE);
        }

        @Test
        @DisplayName("throws InsufficientStockException when over-removing")
        void throws_whenOverRemoving() {
            StockLevel blocked = stockLevel(BLOCKED, 5);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.of(blocked));

            assertThatThrownBy(() -> service.removeBlockedStock(productId, 10, 1L))
                    .isInstanceOf(InsufficientStockException.class);

            assertThat(blocked.getOnHandQuantity()).isEqualTo(5);
            verify(stockLevelRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when no BLOCKED row exists")
        void throws_whenNoBlockedRow() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, BLOCKED))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.removeBlockedStock(productId, 10, 1L))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════
    //  decreaseAvailableStock (transfer dispatch)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("decreaseAvailableStock (transfer dispatch)")
    class DecreaseAvailable {

        @Test
        @DisplayName("decrements AVAILABLE when sufficient")
        void decrements_whenSufficient() {
            StockLevel available = stockLevel(AVAILABLE, 100);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.of(available));

            service.decreaseAvailableStock(productId, 40, 1L);

            assertThat(available.getOnHandQuantity()).isEqualTo(60);
            verify(stockLevelRepository).save(available);
        }

        @Test
        @DisplayName("throws InsufficientStockException when insufficient")
        void throws_whenInsufficient() {
            StockLevel available = stockLevel(AVAILABLE, 10);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.of(available));

            assertThatThrownBy(() -> service.decreaseAvailableStock(productId, 40, 1L))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessageContaining("available");

            assertThat(available.getOnHandQuantity()).isEqualTo(10);
            verify(stockLevelRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when no AVAILABLE row exists")
        void throws_whenNoAvailableRow() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.decreaseAvailableStock(productId, 10, 1L))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════
    //  increaseAvailableStock (transfer receive)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("increaseAvailableStock (transfer receive)")
    class IncreaseAvailable {

        @Test
        @DisplayName("creates AVAILABLE row when none exists")
        void createsAvailable_whenNoneExists() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.empty());
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));

            service.increaseAvailableStock(productId, 25, 1L);

            ArgumentCaptor<StockLevel> captor = ArgumentCaptor.forClass(StockLevel.class);
            verify(stockLevelRepository).save(captor.capture());
            StockLevel saved = captor.getValue();

            assertThat(saved.getStockType()).isEqualTo(AVAILABLE);
            assertThat(saved.getOnHandQuantity()).isEqualTo(25);
        }

        @Test
        @DisplayName("adds to an existing AVAILABLE row")
        void addsToExisting() {
            StockLevel available = stockLevel(AVAILABLE, 100);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, AVAILABLE))
                    .thenReturn(Optional.of(available));

            service.increaseAvailableStock(productId, 50, 1L);

            assertThat(available.getOnHandQuantity()).isEqualTo(150);
            verify(stockLevelRepository).save(available);
        }
    }
}
