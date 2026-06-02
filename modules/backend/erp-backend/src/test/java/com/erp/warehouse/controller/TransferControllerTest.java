package com.erp.warehouse.controller;

import com.erp.inventory.entity.Product;
import com.erp.warehouse.domain.TransferItem;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.dto.CreateTransferRequest;
import com.erp.warehouse.dto.TransferItemDTO;
import com.erp.warehouse.dto.TransferResponse;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.service.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure Mockito unit tests for {@link TransferController}.
 * Service fully mocked. Static TransferMapper runs over real domain objects
 * so the controller→mapper→DTO wiring is also exercised.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransferController — pure unit test")
class TransferControllerTest {

    @Mock private TransferService transferService;
    private TransferController controller;

    @BeforeEach
    void setUp() {
        controller = new TransferController(transferService);
    }

    private UUID productId = UUID.randomUUID();

    // --- helpers ------------------------------------------------------------

    private Warehouse warehouse(long id, String name) {
        Warehouse w = new Warehouse();
        w.setId(id);
        w.setName(name);
        return w;
    }

    private Product product(UUID id, String name) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private WarehouseTransfer transfer(long id, TransferStatus status,
                                       Warehouse src, Warehouse dst) {
        WarehouseTransfer t = new WarehouseTransfer();
        t.setId(id);
        t.setSourceWarehouse(src);
        t.setDestinationWarehouse(dst);
        t.setTransferDate(LocalDate.now());
        t.setStatus(status);
        t.setTotalQuantity(0);
        TransferItem item = new TransferItem();
        item.setId(1L);
        item.setWarehouseTransfer(t);
        item.setProduct(product(productId, "Paracetamol"));
        item.setBatchNumber("B-001");
        item.setQuantity(10);
        item.setRequestedQuantity(10);
        t.setItems(List.of(item));
        return t;
    }

    // --- tests --------------------------------------------------------------

    @Test
    @DisplayName("POST /api/warehouse/transfers → 201, forwards mapped items")
    void createTransfer_returns201_andForwardsMappedItems() {
        Warehouse src = warehouse(1L, "Main");
        Warehouse dst = warehouse(2L, "Satellite");
        CreateTransferRequest request = new CreateTransferRequest(
                1L, 2L, List.of(new TransferItemDTO(productId, "B-001", 10)));

        when(transferService.createTransfer(eq(1L), eq(2L), any()))
                .thenReturn(transfer(77L, TransferStatus.PENDING, src, dst));

        ResponseEntity<TransferResponse> response = controller.createTransfer(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().id()).isEqualTo(77L);
        assertThat(response.getBody().status()).isEqualTo("PENDING");
        assertThat(response.getBody().sourceWarehouseName()).isEqualTo("Main");
        assertThat(response.getBody().destinationWarehouseName()).isEqualTo("Satellite");
        assertThat(response.getBody().items()).hasSize(1);

        // Controller must transform each DTO into TransferItemInput
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TransferService.TransferItemInput>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(transferService).createTransfer(eq(1L), eq(2L), captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).productId()).isEqualTo(productId);
        assertThat(captor.getValue().get(0).quantity()).isEqualTo(10);
        assertThat(captor.getValue().get(0).batchNumber()).isEqualTo("B-001");
    }

    @Test
    @DisplayName("POST /api/warehouse/transfers/{id}/dispatch → 200 with IN_TRANSIT")
    void dispatch_returns200() {
        Warehouse src = warehouse(1L, "A");
        Warehouse dst = warehouse(2L, "B");
        when(transferService.dispatchTransfer(77L))
                .thenReturn(transfer(77L, TransferStatus.IN_TRANSIT, src, dst));

        ResponseEntity<TransferResponse> response = controller.dispatchTransfer(77L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().status()).isEqualTo("IN_TRANSIT");
        verify(transferService).dispatchTransfer(77L);
    }

    @Test
    @DisplayName("POST /api/warehouse/transfers/{id}/receive → 200 with COMPLETED")
    void receive_returns200() {
        Warehouse src = warehouse(1L, "A");
        Warehouse dst = warehouse(2L, "B");
        when(transferService.receiveTransfer(77L))
                .thenReturn(transfer(77L, TransferStatus.COMPLETED, src, dst));

        ResponseEntity<TransferResponse> response = controller.receiveTransfer(77L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().status()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("GET /api/warehouse/transfers with no filter → calls getAll()")
    void list_noFilter_delegatesToGetAll() {
        when(transferService.getAll()).thenReturn(List.of());

        ResponseEntity<List<TransferResponse>> response =
                controller.listTransfers(null, null, null, null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        verify(transferService).getAll();
    }

    @Test
    @DisplayName("GET /api/warehouse/transfers?status= → calls getByStatus()")
    void list_withStatus_delegatesToGetByStatus() {
        when(transferService.getByStatus(TransferStatus.PENDING)).thenReturn(List.of());

        controller.listTransfers(TransferStatus.PENDING, null, null, null);

        verify(transferService).getByStatus(TransferStatus.PENDING);
    }

    @Test
    @DisplayName("GET /api/warehouse/transfers?sourceWarehouseId= → calls getBySourceWarehouse()")
    void list_withSource_delegatesToBySource() {
        when(transferService.getBySourceWarehouse(1L)).thenReturn(List.of());

        controller.listTransfers(null, 1L, null, null);

        verify(transferService).getBySourceWarehouse(1L);
    }

    @Test
    @DisplayName("GET /api/warehouse/transfers?destinationWarehouseId= → calls getByDestinationWarehouse()")
    void list_withDestination_delegatesToByDestination() {
        when(transferService.getByDestinationWarehouse(2L)).thenReturn(List.of());

        controller.listTransfers(null, null, 2L, null);

        verify(transferService).getByDestinationWarehouse(2L);
    }

    @Test
    @DisplayName("GET /api/warehouse/transfers/{id} → 200")
    void getOne_returnsResponse() {
        when(transferService.getById(77L))
                .thenReturn(transfer(77L, TransferStatus.PENDING,
                        warehouse(1L, "A"), warehouse(2L, "B")));

        ResponseEntity<TransferResponse> response = controller.getTransfer(77L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().id()).isEqualTo(77L);
    }
}
