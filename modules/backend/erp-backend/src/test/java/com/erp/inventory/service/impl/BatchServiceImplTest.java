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
import java.util.UUID;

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

    private UUID batchId = UUID.randomUUID();
    private UUID productId = UUID.randomUUID();
    private UUID locationId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();

    @Test
    void getBatch_throwsNotFound_whenMissing() {
        when(batchRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.getBatch(missingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void getBatch_returnsDto_whenFound() {
        Batch batch = new Batch();
        batch.setId(batchId);
        Product p = new Product();
        p.setId(productId);
        p.setName("P");
        batch.setProduct(p);
        when(batchRepository.findById(batchId)).thenReturn(Optional.of(batch));
        BatchDto dto = new BatchDto(batchId, productId, "P", null, null, null, null, null, null, null, null, null, null);
        when(batchMapper.toDto(batch)).thenReturn(dto);

        BatchDto result = batchService.getBatch(batchId);

        assertThat(result.id()).isEqualTo(batchId);
        assertThat(result.productId()).isEqualTo(productId);
    }

    @Test
    void create_usesProduct() {
        UpsertBatchRequest request = new UpsertBatchRequest(productId, "B-001", null, null, null, LocalDate.now().plusYears(1), null, null, null, null);
        Product product = new Product();
        product.setId(productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        Batch saved = new Batch();
        saved.setId(batchId);
        when(batchRepository.save(any(Batch.class))).thenReturn(saved);
        when(batchMapper.toDto(saved)).thenReturn(new BatchDto(batchId, productId, null, "B-001", null, null, null, null, null, null, null, null, null));

        BatchDto result = batchService.create(request);

        assertThat(result).isNotNull();
        verify(batchRepository).save(any(Batch.class));
    }

    @Test
    void delete_removesBatch() {
        Batch batch = new Batch();
        batch.setId(batchId);
        when(batchRepository.findById(batchId)).thenReturn(Optional.of(batch));

        batchService.delete(batchId);

        verify(batchRepository).delete(batch);
    }
}
