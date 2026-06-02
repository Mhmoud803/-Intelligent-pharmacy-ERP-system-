package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;
import com.erp.inventory.exception.ConflictException;
import com.erp.inventory.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class LowStockServiceImplTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private LowStockServiceImpl lowStockService;

    private UUID productId = UUID.randomUUID();
    private UUID locationId = UUID.randomUUID();

    @Test
    @SuppressWarnings("unchecked")
    void getLowStockProducts_returnsListFromQuery() {
        List<LowStockProductDto> expected = List.of(
                new LowStockProductDto(productId, "P1", "SKU1", 10, "Cat", locationId, "Loc", 5, 10, 15, null, null, false));
        when(jdbcTemplate.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
                .thenReturn(expected);

        List<LowStockProductDto> result = lowStockService.getLowStockProducts(null, null, locationId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).productId()).isEqualTo(productId);
    }
    
    @Test
    void getLowStockProducts_throwsExceptionWhenLocationIdIsNull() {
        assertThatThrownBy(() -> lowStockService.getLowStockProducts(null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Location ID is required");
    }

    @Test
    void createReplenishmentRequest_throwsNotFound_whenProductMissing() {
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM products WHERE product_id = ?"), eq(Integer.class), eq(productId)))
                .thenReturn(0);

        assertThatThrownBy(() -> lowStockService.createReplenishmentRequest(
                new CreateReplenishmentRequest(productId, 50, null, null, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(productId.toString());
    }

    @Test
    void createReplenishmentRequest_throwsConflict_whenOpenRequestExists() {
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM products WHERE product_id = ?"), eq(Integer.class), eq(productId)))
                .thenReturn(1);
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(productId), isNull(), isNull())).thenReturn(1);

        assertThatThrownBy(() -> lowStockService.createReplenishmentRequest(
                new CreateReplenishmentRequest(productId, 50, null, null, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("open replenishment");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getReplenishmentRequest_returnsDto() {
        ReplenishmentRequestDto dto = new ReplenishmentRequestDto(
                1L, productId, "P", UUID.randomUUID(), "Loc", null, null, 30, "OPEN", LocalDate.now(), null);
        when(jdbcTemplate.queryForObject(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(1L)))
                .thenReturn(dto);

        ReplenishmentRequestDto result = lowStockService.getReplenishmentRequest(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.productId()).isEqualTo(productId);
    }

    @Test
    void hasOpenRequest_returnsTrueWhenCountPositive() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(productId), isNull(), isNull())).thenReturn(1);

        assertThat(lowStockService.hasOpenRequest(productId, null)).isTrue();
    }

    @Test
    void hasOpenRequest_returnsFalseWhenCountZero() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(productId), isNull(), isNull())).thenReturn(0);

        assertThat(lowStockService.hasOpenRequest(productId, null)).isFalse();
    }
}
