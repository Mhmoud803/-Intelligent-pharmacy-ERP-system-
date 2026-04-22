package com.erp.warehouse.controller;

import com.erp.shared.entity.Supplier;
import com.erp.shared.entity.User;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.CreateReceiptRequest;
import com.erp.warehouse.dto.InspectReceiptRequest;
import com.erp.warehouse.dto.InspectionResponse;
import com.erp.warehouse.dto.ReceiptResponse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.service.GoodsReceiptService;
import com.erp.warehouse.service.InspectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("GoodsReceiptController — pure unit test")
class GoodsReceiptControllerTest {

    @Mock private GoodsReceiptService receiptService;
    @Mock private InspectionService inspectionService;
    private GoodsReceiptController controller;

    @BeforeEach
    void setUp() {
        controller = new GoodsReceiptController(receiptService, inspectionService);
    }

    // --- helpers ------------------------------------------------------------

    private Warehouse warehouse(long id, String name) {
        Warehouse w = new Warehouse();
        w.setId(id);
        w.setName(name);
        return w;
    }

    private GoodsReceipt receipt(long id, GoodsReceiptStatus status) {
        GoodsReceipt r = new GoodsReceipt();
        r.setId(id);
        r.setStatus(status);
        r.setWarehouse(warehouse(1L, "Main"));
        r.setReceivedAt(LocalDateTime.now());
        r.setCreatedAt(LocalDateTime.now());
        r.setLines(new ArrayList<>());
        r.setInspections(new ArrayList<>());
        Supplier s = new Supplier();
        s.setSupplierId(9L);
        s.setSupplierName("Acme");
        r.setSupplier(s);
        User u = new User();
        u.setUserId(100L);
        r.setCreatedBy(u);
        return r;
    }

    // --- tests --------------------------------------------------------------

    @Test
    @DisplayName("POST /api/warehouse/receipts → 201 with receipt response")
    void createReceipt_returns201() {
        CreateReceiptRequest request = new CreateReceiptRequest(50L, 1L, 100L);
        when(receiptService.createReceipt(50L, 1L, 100L))
                .thenReturn(receipt(7L, GoodsReceiptStatus.PENDING));

        ResponseEntity<ReceiptResponse> response = controller.createReceipt(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().id()).isEqualTo(7L);
        assertThat(response.getBody().status()).isEqualTo("PENDING");
        assertThat(response.getBody().warehouseName()).isEqualTo("Main");
        verify(receiptService).createReceipt(50L, 1L, 100L);
    }

    @Test
    @DisplayName("POST /api/warehouse/receipts/{id}/confirm → 200 with RELEASED status")
    void confirm_returns200() {
        when(receiptService.confirmReceipt(7L))
                .thenReturn(receipt(7L, GoodsReceiptStatus.RELEASED));

        ResponseEntity<ReceiptResponse> response = controller.confirmReceipt(7L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().status()).isEqualTo("RELEASED");
    }

    @Test
    @DisplayName("POST /api/warehouse/receipts/{id}/inspect → 200 with inspection response")
    void inspect_returns200() {
        InspectReceiptRequest request = new InspectReceiptRequest(
                InspectionStatus.PASSED, 100L, "Looks good");

        GoodsReceipt parent = receipt(7L, GoodsReceiptStatus.PENDING);
        InspectionRecord record = new InspectionRecord();
        record.setId(200L);
        record.setGoodsReceipt(parent);
        record.setStatus(InspectionStatus.PASSED);
        User inspector = new User();
        inspector.setUserId(100L);
        record.setInspectedBy(inspector);
        record.setInspectedAt(LocalDateTime.now());
        record.setNotes("Looks good");

        when(inspectionService.inspectReceipt(7L, InspectionStatus.PASSED, 100L, "Looks good"))
                .thenReturn(record);

        ResponseEntity<InspectionResponse> response = controller.inspectReceipt(7L, request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().status()).isEqualTo("PASSED");
        assertThat(response.getBody().notes()).isEqualTo("Looks good");
        verify(inspectionService).inspectReceipt(7L, InspectionStatus.PASSED, 100L, "Looks good");
    }

    // --- list filters -------------------------------------------------------

    @Test
    @DisplayName("GET /api/warehouse/receipts with no filter → getAll()")
    void list_noFilter() {
        when(receiptService.getAll()).thenReturn(List.of());

        controller.listReceipts(null, null);

        verify(receiptService).getAll();
    }

    @Test
    @DisplayName("GET /api/warehouse/receipts?warehouseId= → getByWarehouse()")
    void list_byWarehouseOnly() {
        when(receiptService.getByWarehouse(1L)).thenReturn(List.of());

        controller.listReceipts(null, 1L);

        verify(receiptService).getByWarehouse(1L);
    }

    @Test
    @DisplayName("GET /api/warehouse/receipts?status= → getByStatus()")
    void list_byStatusOnly() {
        when(receiptService.getByStatus(GoodsReceiptStatus.RELEASED)).thenReturn(List.of());

        controller.listReceipts(GoodsReceiptStatus.RELEASED, null);

        verify(receiptService).getByStatus(GoodsReceiptStatus.RELEASED);
    }

    @Test
    @DisplayName("GET /api/warehouse/receipts?status=&warehouseId= → filter over getByWarehouse()")
    void list_byStatusAndWarehouse_filtersInMemory() {
        GoodsReceipt kept = receipt(1L, GoodsReceiptStatus.RELEASED);
        GoodsReceipt dropped = receipt(2L, GoodsReceiptStatus.BLOCKED);
        when(receiptService.getByWarehouse(1L)).thenReturn(List.of(kept, dropped));

        ResponseEntity<List<ReceiptResponse>> response =
                controller.listReceipts(GoodsReceiptStatus.RELEASED, 1L);

        // Controller intersects: getByWarehouse() then filter by status in-memory
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).status()).isEqualTo("RELEASED");
    }

    @Test
    @DisplayName("GET /api/warehouse/receipts/{id} → 200 with receipt")
    void getOne_returnsResponse() {
        when(receiptService.getById(7L))
                .thenReturn(receipt(7L, GoodsReceiptStatus.BLOCKED));

        ResponseEntity<ReceiptResponse> response = controller.getReceipt(7L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().id()).isEqualTo(7L);
    }
}
