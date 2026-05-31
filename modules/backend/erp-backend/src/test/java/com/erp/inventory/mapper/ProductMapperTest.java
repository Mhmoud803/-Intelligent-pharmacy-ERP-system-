package com.erp.inventory.mapper;

import com.erp.inventory.entity.MeasurementUnit;
import com.erp.inventory.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMapperTest {

    private ProductMapper mapper;

    private UUID productId = UUID.randomUUID();
    private UUID productId2 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mapper = new ProductMapper();
    }

    @Test
    void toDto_returnsNull_whenEntityIsNull() {
        assertThat(mapper.toDto(null)).isNull();
    }

    @Test
    void toDto_mapsBasicFields() {
        Product product = new Product();
        product.setId(productId);
        product.setName("Aspirin");
        product.setBarcode("123");
        product.setSku("SKU-1");
        product.setCost(100);
        product.setSellingPrice(150);
        product.setIsDrug(true);
        product.setControlledSubstance(false);
        product.setCategories(new HashSet<>());
        product.setIngredients(new HashSet<>());

        var dto = mapper.toDto(product);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(productId);
        assertThat(dto.name()).isEqualTo("Aspirin");
        assertThat(dto.barcode()).isEqualTo("123");
        assertThat(dto.sku()).isEqualTo("SKU-1");
        assertThat(dto.cost()).isEqualTo(100);
        assertThat(dto.sellingPrice()).isEqualTo(150);
        assertThat(dto.isDrug()).isTrue();
        assertThat(dto.controlledSubstance()).isFalse();
        assertThat(dto.categories()).isEmpty();
        assertThat(dto.ingredients()).isEmpty();
    }

    @Test
    void toDto_mapsMeasurementUnit() {
        MeasurementUnit mu = new MeasurementUnit();
        mu.setId(1);
        mu.setName("Tablet");
        Product product = new Product();
        product.setId(productId2);
        product.setName("P");
        product.setMeasurementUnit(mu);
        product.setCategories(new HashSet<>());
        product.setIngredients(new HashSet<>());

        var dto = mapper.toDto(product);

        assertThat(dto.measurementUnitId()).isEqualTo(1);
        assertThat(dto.measurementUnitName()).isEqualTo("Tablet");
    }
}
