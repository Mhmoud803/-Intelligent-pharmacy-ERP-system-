package com.erp.inventory.service.impl;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.entity.BatchTransactionLog;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.BatchTransactionLogRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BatchServiceImplTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchTransactionLogRepository batchTransactionLogRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    void getBatch_throwsNotFound_whenMissing() {
        when(batchRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.getBatch(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void getBatch_returnsDto_whenFound() {
        Batch batch = new Batch();
        batch.setId(1);
        Product p = new Product();
        p.setId(10);
        p.setName("P");
        Location loc = new Location();
        loc.setId(20);
        loc.setLocationName("WH");
        batch.setProduct(p);
        batch.setLocation(loc);
        batch.setStockType(StockType.AVAILABLE);
        when(batchRepository.findById(1)).thenReturn(Optional.of(batch));
        BatchDto dto = new BatchDto(1, 10, "P", 20, "WH", StockType.AVAILABLE, 100, null, null, null, null, null, null, null, null, null, null);
        when(batchMapper.toDto(batch)).thenReturn(dto);

        BatchDto result = batchService.getBatch(1);

        assertThat(result.id()).isEqualTo(1);
        assertThat(result.productId()).isEqualTo(10);
    }

    @Test
    void create_usesProductAndLocation() {
        UpsertBatchRequest request = new UpsertBatchRequest(10, 20, StockType.AVAILABLE, 50, "B-001", null, null, null, LocalDate.now().plusYears(1), null, null, null, null);
        Product product = new Product();
        product.setId(10);
        Location location = new Location();
        location.setId(20);
        when(productRepository.findById(10)).thenReturn(Optional.of(product));
        when(locationRepository.findById(20)).thenReturn(Optional.of(location));
        Batch saved = new Batch();
        saved.setId(1);
        when(batchRepository.save(any(Batch.class))).thenReturn(saved);
        when(batchMapper.toDto(saved)).thenReturn(new BatchDto(1, 10, null, 20, null, StockType.AVAILABLE, 50, "B-001", null, null, null, null, null, null, null, null, null));

        BatchDto result = batchService.create(request);

        assertThat(result).isNotNull();
        verify(batchRepository).save(any(Batch.class));
    }

    @Test
    void delete_removesBatch() {
        Batch batch = new Batch();
        batch.setId(1);
        when(batchRepository.findById(1)).thenReturn(Optional.of(batch));

        batchService.delete(1);

        verify(batchRepository).delete(batch);
    }
}
