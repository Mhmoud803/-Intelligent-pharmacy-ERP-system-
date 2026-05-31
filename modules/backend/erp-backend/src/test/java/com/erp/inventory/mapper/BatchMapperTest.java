package com.erp.inventory.mapper;

import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BatchMapperTest {

    private BatchMapper mapper;

    private UUID batchId1 = UUID.randomUUID();
    private UUID batchId2 = UUID.randomUUID();
    private UUID batchId3 = UUID.randomUUID();
    private UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mapper = new BatchMapper();
    }

    @Test
    void toDto_returnsNull_whenEntityIsNull() {
        assertThat(mapper.toDto(null)).isNull();
    }

    @Test
    void toDto_mapsBasicFields() {
        Product p = new Product();
        p.setId(productId);
        p.setName("Product A");
        Batch batch = new Batch();
        batch.setId(batchId1);
        batch.setProduct(p);
        batch.setBatchNumber("B-001");
        batch.setCost(50);
        batch.setExpiryDate(LocalDate.of(2026, 6, 30));

        BatchDto dto = mapper.toDto(batch);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(batchId1);
        assertThat(dto.productId()).isEqualTo(productId);
        assertThat(dto.productName()).isEqualTo("Product A");
        assertThat(dto.batchNumber()).isEqualTo("B-001");
        assertThat(dto.cost()).isEqualTo(50);
        assertThat(dto.expiryDate()).isEqualTo(LocalDate.of(2026, 6, 30));
    }

    @Test
    void toDto_mapsParentBatchIdWhenSet() {
        Batch parent = new Batch();
        parent.setId(batchId2);
        Product p = new Product();
        p.setId(productId);
        Batch batch = new Batch();
        batch.setId(batchId3);
        batch.setProduct(p);
        batch.setParentBatch(parent);

        BatchDto dto = mapper.toDto(batch);

        assertThat(dto.parentBatchId()).isEqualTo(batchId2);
    }
}
