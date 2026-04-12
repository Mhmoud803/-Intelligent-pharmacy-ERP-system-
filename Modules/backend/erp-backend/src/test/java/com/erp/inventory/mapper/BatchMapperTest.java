package com.erp.inventory.mapper;

import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.enums.StockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BatchMapperTest {

    private BatchMapper mapper;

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
        p.setId(10);
        p.setName("Product A");
        Location loc = new Location();
        loc.setId(20);
        loc.setLocationName("WH1");
        Batch batch = new Batch();
        batch.setId(1);
        batch.setProduct(p);
        batch.setLocation(loc);
        batch.setStockType(StockType.AVAILABLE);
        batch.setQuantity(100);
        batch.setBatchNumber("B-001");
        batch.setCost(50);
        batch.setExpiryDate(LocalDate.of(2026, 6, 30));

        BatchDto dto = mapper.toDto(batch);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(1);
        assertThat(dto.productId()).isEqualTo(10);
        assertThat(dto.productName()).isEqualTo("Product A");
        assertThat(dto.locationId()).isEqualTo(20);
        assertThat(dto.locationName()).isEqualTo("WH1");
        assertThat(dto.stockType()).isEqualTo(StockType.AVAILABLE);
        assertThat(dto.quantity()).isEqualTo(100);
        assertThat(dto.batchNumber()).isEqualTo("B-001");
        assertThat(dto.cost()).isEqualTo(50);
        assertThat(dto.expiryDate()).isEqualTo(LocalDate.of(2026, 6, 30));
    }

    @Test
    void toDto_mapsParentBatchIdWhenSet() {
        Batch parent = new Batch();
        parent.setId(99);
        Product p = new Product();
        p.setId(1);
        Location loc = new Location();
        loc.setId(2);
        Batch batch = new Batch();
        batch.setId(100);
        batch.setProduct(p);
        batch.setLocation(loc);
        batch.setParentBatch(parent);

        BatchDto dto = mapper.toDto(batch);

        assertThat(dto.parentBatchId()).isEqualTo(99);
    }
}
