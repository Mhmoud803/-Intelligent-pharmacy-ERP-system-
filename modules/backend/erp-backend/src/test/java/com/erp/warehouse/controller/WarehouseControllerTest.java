package com.erp.warehouse.controller;

import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.CreateWarehouseRequest;
import com.erp.warehouse.dto.DashboardResponse;
import com.erp.warehouse.dto.WarehouseResponse;
import com.erp.warehouse.dto.WarehouseBatchDto;
import com.erp.warehouse.dto.WarehouseProductSumDto;
import com.erp.security.service.TenantLocationAccess;
import com.erp.warehouse.service.DashboardService;
import com.erp.warehouse.service.WarehouseProductService;
import com.erp.warehouse.service.WarehouseStockService;
import com.erp.warehouse.service.WarehouseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WarehouseController — pure unit test")
class WarehouseControllerTest {

    @Mock private WarehouseService warehouseService;
    @Mock private DashboardService dashboardService;
    @Mock private WarehouseStockService warehouseStockService;
    @Mock private TenantLocationAccess tenantLocationAccess;
    @Mock private WarehouseProductService warehouseProductService;
    private WarehouseController controller;

    private UUID locationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        controller = new WarehouseController(
                warehouseService, dashboardService, warehouseStockService,
                tenantLocationAccess, warehouseProductService);
    }

    private Warehouse buildWarehouse(Long id, String name) {
        Warehouse w = new Warehouse();
        w.setId(id);
        w.setName(name);
        w.setLocation("City");
        w.setCapacity(1000);
        w.setLocationId(locationId);
        return w;
    }

    @Test
    @DisplayName("GET /api/warehouse/dashboard → 200 with stats")
    void getDashboard_returnsStats() {
        DashboardResponse dashboard = new DashboardResponse(
                new DashboardResponse.ReceiptStats(10, 1, 8, 1),
                new DashboardResponse.TransferStats(2, 5),
                new DashboardResponse.StockRequestStats(3, 7, 0, 0),
                4L);
        when(dashboardService.getDashboard()).thenReturn(dashboard);

        ResponseEntity<DashboardResponse> response = controller.getDashboard();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(dashboard);
    }

    @Test
    @DisplayName("GET /api/warehouse → 200 with list mapped through WarehouseMapper")
    void listWarehouses_returns200() {
        when(warehouseService.getAll())
                .thenReturn(List.of(buildWarehouse(1L, "Main"), buildWarehouse(2L, "Satellite")));

        ResponseEntity<List<WarehouseResponse>> response = controller.listWarehouses();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).extracting(WarehouseResponse::name)
                .containsExactly("Main", "Satellite");
    }

    @Test
    @DisplayName("POST /api/warehouse → 201 created")
    void createWarehouse_returns201() {
        CreateWarehouseRequest request = new CreateWarehouseRequest("New WH", "Cairo", 500, locationId);
        when(warehouseService.create("New WH", "Cairo", 500, locationId))
                .thenReturn(buildWarehouse(42L, "New WH"));

        ResponseEntity<WarehouseResponse> response = controller.createWarehouse(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().id()).isEqualTo(42L);
        assertThat(response.getBody().name()).isEqualTo("New WH");
        verify(warehouseService).create("New WH", "Cairo", 500, locationId);
    }

    @Test
    @DisplayName("GET /api/warehouse/{id} → 200 with single response")
    void getWarehouse_returnsResponse() {
        when(warehouseService.getById(42L)).thenReturn(buildWarehouse(42L, "WH-42"));

        ResponseEntity<WarehouseResponse> response = controller.getWarehouse(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().id()).isEqualTo(42L);
        assertThat(response.getBody().name()).isEqualTo("WH-42");
    }

    @Test
    @DisplayName("GET /api/warehouse/batches?locationId= → 200 with batch list")
    void getBatchesByLocation_returns200() {
        UUID locId = UUID.randomUUID();
        WarehouseBatchDto batch = new WarehouseBatchDto(
                UUID.randomUUID(), UUID.randomUUID(), "Product A", "B-001", 50,
                java.time.LocalDate.now().plusMonths(6));
        when(tenantLocationAccess.resolveForRead(locId)).thenReturn(locId);
        when(warehouseStockService.getBatchesByLocation(locId)).thenReturn(List.of(batch));

        ResponseEntity<List<WarehouseBatchDto>> response = controller.getBatchesByLocation(locId);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).productName()).isEqualTo("Product A");
    }

    @Test
    @DisplayName("GET /api/warehouse/stock/summary?locationId= → 200 with aggregated products")
    void getProductStockSummary_returns200() {
        UUID locId = UUID.randomUUID();
        WarehouseProductSumDto sum = new WarehouseProductSumDto(
                UUID.randomUUID(), "Product A", "SKU-1", 120);
        when(tenantLocationAccess.resolveForRead(locId)).thenReturn(locId);
        when(warehouseStockService.getProductSumsByLocation(locId)).thenReturn(List.of(sum));

        ResponseEntity<List<WarehouseProductSumDto>> response = controller.getProductStockSummary(locId);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).extracting(WarehouseProductSumDto::totalValidQuantity)
                .containsExactly(120);
    }
}
