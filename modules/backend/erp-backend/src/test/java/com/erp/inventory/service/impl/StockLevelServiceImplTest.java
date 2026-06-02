package com.erp.inventory.service.impl;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.entity.StockLevelTransaction;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.StockLevelMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.repository.StockLevelTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pure unit tests for {@link StockLevelServiceImpl}.
 *
 * <p>Replaces a prior MockMvc/@SpringBootTest-based test that was failing to
 * load the application context outside of integration runs. The coverage here
 * is a strict superset: the original negative-quantity scenarios are preserved
 * and expanded to validate every branch of create / update / search / delete.
 */
@ExtendWith(MockitoExtension.class)
class StockLevelServiceImplTest {

    @Mock
    private StockLevelRepository stockLevelRepository;

    @Mock
    private StockLevelTransactionRepository stockLevelTransactionRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private StockLevelMapper stockLevelMapper;

    @Mock
    private com.erp.inventory.repository.BatchRepository batchRepository;

    @InjectMocks
    private StockLevelServiceImpl service;

    private Product product;
    private Location location;
    private StockLevel stockLevel;
    private StockLevelDto dto;
    private UUID productId = UUID.randomUUID();
    private UUID locationId = UUID.randomUUID();
    private UUID stockLevelId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();
    private UUID otherProductId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol 500mg");

        location = new Location();
        location.setId(locationId);
        location.setLocationName("Main Warehouse");

        stockLevel = new StockLevel();
        stockLevel.setId(stockLevelId);
        stockLevel.setProduct(product);
        stockLevel.setLocation(location);
        stockLevel.setStockType("normal");
        stockLevel.setOnHandQuantity(100);
        stockLevel.setDispatchMethod("FIFO");

        dto = new StockLevelDto(stockLevelId, productId, "Paracetamol 500mg", locationId, "Main Warehouse",
                "normal", 100, 100, "FIFO", 0, null);
    }

    @Nested
    @DisplayName("search(productId, locationId)")
    class Search {

        @Test
        @DisplayName("uses findByProductIdAndLocationId when both IDs are present")
        void bothFilters() {
            when(stockLevelRepository.findByProductIdAndLocationId(productId, locationId))
                    .thenReturn(Optional.of(stockLevel));
            when(stockLevelMapper.toDto(stockLevel, 0)).thenReturn(dto);

            assertThat(service.search(productId, locationId)).containsExactly(dto);
            verify(stockLevelRepository, never()).findAll();
        }

        @Test
        @DisplayName("returns empty list when both IDs present but no row matches")
        void bothFilters_noMatch() {
            when(stockLevelRepository.findByProductIdAndLocationId(productId, locationId))
                    .thenReturn(Optional.empty());

            assertThat(service.search(productId, locationId)).isEmpty();
            verifyNoInteractions(stockLevelMapper);
        }

        @Test
        @DisplayName("uses findByProductId when only productId is present")
        void productOnly() {
            when(stockLevelRepository.findByProductId(productId)).thenReturn(List.of(stockLevel));
            when(stockLevelMapper.toDto(stockLevel, 0)).thenReturn(dto);

            assertThat(service.search(productId, null)).containsExactly(dto);
            verify(stockLevelRepository, never()).findAll();
        }

        @Test
        @DisplayName("uses findByLocationId when only locationId is present")
        void locationOnly() {
            when(stockLevelRepository.findByLocationId(locationId)).thenReturn(List.of(stockLevel));
            when(stockLevelMapper.toDto(stockLevel, 0)).thenReturn(dto);

            assertThat(service.search(null, locationId)).containsExactly(dto);
        }

        @Test
        @DisplayName("falls back to findAll() when no filters are provided")
        void noFilters() {
            when(stockLevelRepository.findAll()).thenReturn(List.of(stockLevel));
            when(stockLevelMapper.toDto(stockLevel, 0)).thenReturn(dto);

            assertThat(service.search(null, null)).containsExactly(dto);
        }
    }

    @Nested
    @DisplayName("create(request)")
    class Create {

        @Test
        @DisplayName("throws IllegalArgumentException with 'non-negative' when quantity is negative")
        void throws_whenQuantityNegative() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, locationId, "normal", -5, "FIFO");

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("non-negative");

            verifyNoInteractions(productRepository, locationRepository, stockLevelRepository,
                    stockLevelTransactionRepository, stockLevelMapper);
        }

        @Test
        @DisplayName("creates a new StockLevel when none exists for the (product, location) pair")
        void createsNew_whenNoExistingRow() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, locationId, "normal", 50, "FIFO");

            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
            when(stockLevelRepository.findByProductIdAndLocationId(productId, locationId))
                    .thenReturn(Optional.empty());
            when(stockLevelRepository.save(any(StockLevel.class))).thenAnswer(inv -> {
                StockLevel sl = inv.getArgument(0);
                sl.setId(stockLevelId);
                return sl;
            });
            when(stockLevelMapper.toDto(any(StockLevel.class))).thenReturn(dto);

            service.create(request);

            ArgumentCaptor<StockLevel> captor = ArgumentCaptor.forClass(StockLevel.class);
            verify(stockLevelRepository).save(captor.capture());
            StockLevel persisted = captor.getValue();

            assertThat(persisted.getProduct()).isSameAs(product);
            assertThat(persisted.getLocation()).isSameAs(location);
            assertThat(persisted.getStockType()).isEqualTo("normal");
            assertThat(persisted.getOnHandQuantity()).isEqualTo(50);
            assertThat(persisted.getDispatchMethod()).isEqualTo("FIFO");

            ArgumentCaptor<StockLevelTransaction> txCaptor =
                    ArgumentCaptor.forClass(StockLevelTransaction.class);
            verify(stockLevelTransactionRepository).save(txCaptor.capture());
            StockLevelTransaction tx = txCaptor.getValue();
            assertThat(tx.getOperationType()).isEqualTo("CREATE");
            assertThat(tx.getQuantityBefore()).isNull();
            assertThat(tx.getQuantityAfter()).isEqualTo(50);
        }

        @Test
        @DisplayName("reuses an existing StockLevel row when (product, location) already has one")
        void reusesExistingRow() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, locationId, "blocked", 99, "LIFO");
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
            when(stockLevelRepository.findByProductIdAndLocationId(productId, locationId))
                    .thenReturn(Optional.of(stockLevel));
            when(stockLevelRepository.save(stockLevel)).thenReturn(stockLevel);
            when(stockLevelMapper.toDto(stockLevel)).thenReturn(dto);

            service.create(request);

            assertThat(stockLevel.getStockType()).isEqualTo("blocked");
            assertThat(stockLevel.getOnHandQuantity()).isEqualTo(99);
            assertThat(stockLevel.getDispatchMethod()).isEqualTo("LIFO");
        }

        @Test
        @DisplayName("throws NotFoundException when product is missing")
        void throwsWhenProductMissing() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    missingId, locationId, "normal", 1, "FIFO");
            when(productRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Product")
                    .hasMessageContaining(missingId.toString());

            verify(stockLevelRepository, never()).save(any());
            verifyNoInteractions(stockLevelTransactionRepository);
        }

        @Test
        @DisplayName("throws NotFoundException when location is missing")
        void throwsWhenLocationMissing() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, missingId, "normal", 1, "FIFO");
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Location")
                    .hasMessageContaining(missingId.toString());

            verify(stockLevelRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getStockLevel(id)")
    class GetStockLevel {

        @Test
        @DisplayName("returns mapped DTO when found")
        void returnsMappedDto() {
            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));
            when(stockLevelMapper.toDto(stockLevel)).thenReturn(dto);

            assertThat(service.getStockLevel(stockLevelId)).isEqualTo(dto);
        }

        @Test
        @DisplayName("throws NotFoundException with id when missing")
        void throwsWhenMissing() {
            when(stockLevelRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getStockLevel(missingId))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verifyNoInteractions(stockLevelMapper);
        }
    }

    @Nested
    @DisplayName("update(id, request)")
    class Update {

        @Test
        @DisplayName("throws IllegalArgumentException with 'non-negative' when quantity is negative")
        void throws_whenQuantityNegative() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, locationId, "normal", -1, null);

            assertThatThrownBy(() -> service.update(stockLevelId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("non-negative");

            verify(stockLevelRepository, never()).findById(any());
            verify(stockLevelRepository, never()).save(any());
            verifyNoInteractions(stockLevelTransactionRepository);
        }

        @Test
        @DisplayName("applies only non-null fields and records a transaction with before/after")
        void appliesOnlyNonNullFields_andRecordsTransaction() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    null, null, "quarantine", 150, null);

            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));
            when(stockLevelRepository.save(stockLevel)).thenReturn(stockLevel);
            when(stockLevelMapper.toDto(stockLevel)).thenReturn(dto);

            service.update(stockLevelId, request);

            assertThat(stockLevel.getStockType()).isEqualTo("quarantine");
            assertThat(stockLevel.getOnHandQuantity()).isEqualTo(150);
            assertThat(stockLevel.getDispatchMethod())
                    .as("dispatchMethod should not change when request value is null")
                    .isEqualTo("FIFO");
            assertThat(stockLevel.getProduct()).isSameAs(product);
            assertThat(stockLevel.getLocation()).isSameAs(location);

            ArgumentCaptor<StockLevelTransaction> captor =
                    ArgumentCaptor.forClass(StockLevelTransaction.class);
            verify(stockLevelTransactionRepository).save(captor.capture());
            StockLevelTransaction tx = captor.getValue();
            assertThat(tx.getOperationType()).isEqualTo("UPDATE");
            assertThat(tx.getQuantityBefore()).isEqualTo(100);
            assertThat(tx.getQuantityAfter()).isEqualTo(150);
        }

        @Test
        @DisplayName("swaps product when productId changes to a different one")
        void swapsProduct_whenProductIdChanges() {
            Product other = new Product();
            other.setId(otherProductId);
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    otherProductId, null, null, null, null);

            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));
            when(productRepository.findById(otherProductId)).thenReturn(Optional.of(other));
            when(stockLevelRepository.save(stockLevel)).thenReturn(stockLevel);
            when(stockLevelMapper.toDto(stockLevel)).thenReturn(dto);

            service.update(stockLevelId, request);

            assertThat(stockLevel.getProduct()).isSameAs(other);
        }

        @Test
        @DisplayName("does not re-query product when productId is the same as the current one")
        void skipsProductLookup_whenSameProductId() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    productId, null, null, null, null);

            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));
            when(stockLevelRepository.save(stockLevel)).thenReturn(stockLevel);
            when(stockLevelMapper.toDto(stockLevel)).thenReturn(dto);

            service.update(stockLevelId, request);

            verify(productRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws NotFoundException when the new productId does not exist")
        void throwsWhenNewProductMissing() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    missingId, null, null, null, null);
            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));
            when(productRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(stockLevelId, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Product")
                    .hasMessageContaining(missingId.toString());

            verify(stockLevelRepository, never()).save(any());
            verifyNoInteractions(stockLevelTransactionRepository);
        }

        @Test
        @DisplayName("throws NotFoundException when the stock level does not exist")
        void throwsWhenStockLevelMissing() {
            UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                    null, null, null, 10, null);
            when(stockLevelRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(missingId, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());
        }
    }

    @Nested
    @DisplayName("delete(id)")
    class Delete {

        @Test
        @DisplayName("deletes when stock level exists")
        void deletes_whenExists() {
            when(stockLevelRepository.findById(stockLevelId)).thenReturn(Optional.of(stockLevel));

            service.delete(stockLevelId);

            verify(stockLevelRepository).delete(stockLevel);
        }

        @Test
        @DisplayName("throws NotFoundException when missing")
        void throwsWhenMissing() {
            when(stockLevelRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(missingId))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verify(stockLevelRepository, never()).delete(any(StockLevel.class));
        }
    }
}
