package com.erp.warehouse.controller;

import com.erp.inventory.entity.Product;
import com.erp.warehouse.domain.InventoryNode;
import com.erp.warehouse.domain.NodeStock;
import com.erp.warehouse.domain.ReorderLevel;
import com.erp.warehouse.domain.StockRequest;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.CreateNodeRequest;
import com.erp.warehouse.dto.NodeResponse;
import com.erp.warehouse.dto.NodeStockResponse;
import com.erp.warehouse.dto.StockRequestResponse;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.repo.ReorderLevelRepository;
import com.erp.warehouse.service.NodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("NodeController — pure unit test")
class NodeControllerTest {

    @Mock private NodeService nodeService;
    @Mock private ReorderLevelRepository reorderLevelRepository;
    private NodeController controller;

    private UUID productId100 = UUID.randomUUID();
    private UUID productId101 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        controller = new NodeController(nodeService, reorderLevelRepository);
    }

    // --- helpers ------------------------------------------------------------

    private Warehouse warehouse() {
        Warehouse w = new Warehouse();
        w.setId(1L);
        w.setName("Main");
        return w;
    }

    private InventoryNode node(long id, String name) {
        InventoryNode n = new InventoryNode();
        n.setId(id);
        n.setName(name);
        n.setWarehouse(warehouse());
        n.setLocation("Aisle-1");
        n.setActive(true);
        n.setCreatedAt(LocalDateTime.now());
        return n;
    }

    private Product product(UUID id, String name) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        return p;
    }

    // --- tests --------------------------------------------------------------

    @Test
    @DisplayName("POST /api/nodes → 201 with node response")
    void createNode_returns201() {
        CreateNodeRequest request = new CreateNodeRequest("Cold-Room", 1L, "Aisle-1");
        when(nodeService.createNode("Cold-Room", 1L, "Aisle-1"))
                .thenReturn(node(7L, "Cold-Room"));

        ResponseEntity<NodeResponse> response = controller.createNode(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().id()).isEqualTo(7L);
        assertThat(response.getBody().name()).isEqualTo("Cold-Room");
        assertThat(response.getBody().warehouseName()).isEqualTo("Main");
        verify(nodeService).createNode("Cold-Room", 1L, "Aisle-1");
    }

    @Test
    @DisplayName("GET /api/nodes → 200 with list of nodes")
    void listNodes_returns200() {
        when(nodeService.getAllNodes())
                .thenReturn(List.of(node(1L, "A"), node(2L, "B")));

        ResponseEntity<List<NodeResponse>> response = controller.listNodes();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).extracting(NodeResponse::name).containsExactly("A", "B");
    }

    @Test
    @DisplayName("GET /api/nodes/{id} → 200 with node")
    void getNode_returnsNode() {
        when(nodeService.getById(7L)).thenReturn(node(7L, "Cold-Room"));

        ResponseEntity<NodeResponse> response = controller.getNode(7L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().id()).isEqualTo(7L);
    }

    @Test
    @DisplayName("GET /api/nodes/{id}/stock → 200 with LOW/NORMAL status derived from threshold")
    void getNodeStock_derivesStatusFromThreshold() {
        InventoryNode n = node(7L, "Cold-Room");

        NodeStock lowStock = new NodeStock();
        lowStock.setId(1L);
        lowStock.setNode(n);
        lowStock.setProduct(product(productId100, "Paracetamol"));
        lowStock.setAvailableQuantity(5);

        NodeStock okStock = new NodeStock();
        okStock.setId(2L);
        okStock.setNode(n);
        okStock.setProduct(product(productId101, "Ibuprofen"));
        okStock.setAvailableQuantity(100);

        when(nodeService.getNodeStock(7L)).thenReturn(List.of(lowStock, okStock));

        ReorderLevel rlLow = new ReorderLevel();
        rlLow.setReorderThreshold(50);
        when(reorderLevelRepository.findByProductId(productId100)).thenReturn(Optional.of(rlLow));

        // No reorder level for product 101 → threshold defaults to 0
        when(reorderLevelRepository.findByProductId(productId101)).thenReturn(Optional.empty());

        ResponseEntity<List<NodeStockResponse>> response = controller.getNodeStock(7L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        List<NodeStockResponse> body = response.getBody();
        assertThat(body).hasSize(2);
        // Product 100: qty=5 < threshold=50 → LOW
        assertThat(body.get(0).stockStatus()).isEqualTo("LOW");
        assertThat(body.get(0).reorderThreshold()).isEqualTo(50);
        // Product 101: qty=100 > threshold=0 → NORMAL
        assertThat(body.get(1).stockStatus()).isEqualTo("NORMAL");
        assertThat(body.get(1).reorderThreshold()).isEqualTo(0);
    }

    @Test
    @DisplayName("POST /api/nodes/{id}/check-low-stock/{productId} → 201 when StockRequest created")
    void checkLowStock_returns201_whenRequestCreated() {
        StockRequest req = new StockRequest();
        req.setId(9L);
        req.setNode(node(7L, "Cold-Room"));
        req.setProduct(product(productId100, "Paracetamol"));
        req.setRequestedQuantity(50);
        req.setStatus(StockRequestStatus.PENDING);
        req.setCreatedAt(LocalDateTime.now());

        when(nodeService.checkAndRequestStock(7L, productId100)).thenReturn(req);

        ResponseEntity<StockRequestResponse> response =
                controller.checkLowStock(7L, productId100);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().id()).isEqualTo(9L);
        assertThat(response.getBody().status()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("POST /api/nodes/{id}/check-low-stock/{productId} → 200 empty when no reorder needed")
    void checkLowStock_returns200_whenServiceReturnsNull() {
        when(nodeService.checkAndRequestStock(7L, productId100)).thenReturn(null);

        ResponseEntity<StockRequestResponse> response =
                controller.checkLowStock(7L, productId100);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("GET /api/nodes/requests → 200 with list")
    void listRequests_returns200() {
        StockRequest req = new StockRequest();
        req.setId(9L);
        req.setNode(node(7L, "Cold-Room"));
        req.setProduct(product(productId100, "Paracetamol"));
        req.setRequestedQuantity(50);
        req.setStatus(StockRequestStatus.FULFILLED);
        req.setCreatedAt(LocalDateTime.now());
        when(nodeService.getAllRequests()).thenReturn(List.of(req));

        ResponseEntity<List<StockRequestResponse>> response = controller.listRequests();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).status()).isEqualTo("FULFILLED");
    }
}
