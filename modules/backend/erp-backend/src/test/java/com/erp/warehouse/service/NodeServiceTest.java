package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.*;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NodeServiceTest {

    @Mock private InventoryNodeRepository nodeRepository;
    @Mock private NodeStockRepository nodeStockRepository;
    @Mock private StockRequestRepository stockRequestRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ReorderLevelRepository reorderLevelRepository;
    @Mock private StockOrchestrationService orchestrationService;

    @InjectMocks private NodeService service;

    private Warehouse warehouse;
    private InventoryNode node;
    private Product product;
    private UUID productId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main WH");

        node = new InventoryNode();
        node.setId(10L);
        node.setName("Branch East");
        node.setWarehouse(warehouse);
        node.setActive(true);

        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol");
    }

    // ════════════════════════════════════════════════════════
    //  createNode
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createNode")
    class CreateNode {

        @Test
        @DisplayName("should create node successfully")
        void shouldCreateNode() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(nodeRepository.save(any(InventoryNode.class)))
                    .thenAnswer(inv -> {
                        InventoryNode n = inv.getArgument(0);
                        n.setId(10L);
                        return n;
                    });

            InventoryNode result = service.createNode("Branch East", 1L, "Location A");

            assertNotNull(result);
            assertEquals("Branch East", result.getName());
            assertEquals(warehouse, result.getWarehouse());
            assertEquals("Location A", result.getLocation());
            assertTrue(result.getActive());
        }

        @Test
        @DisplayName("should throw when warehouse not found")
        void shouldThrow_whenWarehouseNotFound() {
            when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(WarehouseNotFoundException.class,
                    () -> service.createNode("Test", 99L, null));
        }
    }

    // ════════════════════════════════════════════════════════
    //  checkAndRequestStock
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("checkAndRequestStock")
    class CheckAndRequestStock {

        @Test
        @DisplayName("should create request when below threshold")
        void shouldCreateRequest_whenBelowThreshold() {
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(node));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            NodeStock lowStock = new NodeStock();
            lowStock.setNode(node);
            lowStock.setProduct(product);
            lowStock.setAvailableQuantity(10);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId))
                    .thenReturn(Optional.of(lowStock));

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(50);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));

            when(stockRequestRepository.save(any(StockRequest.class)))
                    .thenAnswer(inv -> {
                        StockRequest r = inv.getArgument(0);
                        r.setId(1L);
                        return r;
                    });
            when(stockRequestRepository.findById(1L))
                    .thenReturn(Optional.of(new StockRequest()));

            StockRequest result = service.checkAndRequestStock(10L, productId);

            ArgumentCaptor<StockRequest> captor = ArgumentCaptor.forClass(StockRequest.class);
            verify(stockRequestRepository).save(captor.capture());
            StockRequest saved = captor.getValue();

            assertEquals(node, saved.getNode());
            assertEquals(product, saved.getProduct());
            assertEquals(40, saved.getRequestedQuantity());
            assertEquals(StockRequestStatus.PENDING, saved.getStatus());

            verify(orchestrationService).handleRequest(1L);
        }

        @Test
        @DisplayName("should return null when stock is sufficient")
        void shouldReturnNull_whenStockSufficient() {
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(node));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            NodeStock goodStock = new NodeStock();
            goodStock.setAvailableQuantity(100);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId))
                    .thenReturn(Optional.of(goodStock));

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(50);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));

            StockRequest result = service.checkAndRequestStock(10L, productId);

            assertNull(result);
            verify(stockRequestRepository, never()).save(any());
            verify(orchestrationService, never()).handleRequest(anyLong());
        }

        @Test
        @DisplayName("should create request when no stock record exists")
        void shouldCreateRequest_whenNoStockRecord() {
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(node));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId))
                    .thenReturn(Optional.empty());

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(50);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));

            when(stockRequestRepository.save(any(StockRequest.class)))
                    .thenAnswer(inv -> {
                        StockRequest r = inv.getArgument(0);
                        r.setId(2L);
                        return r;
                    });
            when(stockRequestRepository.findById(2L))
                    .thenReturn(Optional.of(new StockRequest()));

            service.checkAndRequestStock(10L, productId);

            ArgumentCaptor<StockRequest> captor = ArgumentCaptor.forClass(StockRequest.class);
            verify(stockRequestRepository).save(captor.capture());
            assertEquals(50, captor.getValue().getRequestedQuantity());

            verify(orchestrationService).handleRequest(2L);
        }

        @Test
        @DisplayName("should return null when no reorder threshold configured")
        void shouldReturnNull_whenNoThreshold() {
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(node));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId))
                    .thenReturn(Optional.empty());
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.empty());

            StockRequest result = service.checkAndRequestStock(10L, productId);

            assertNull(result);
            verify(stockRequestRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw when node not found")
        void shouldThrow_whenNodeNotFound() {
            when(nodeRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.checkAndRequestStock(999L, productId));
        }

        @Test
        @DisplayName("should throw when product not found")
        void shouldThrow_whenProductNotFound() {
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(node));
            when(productRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.checkAndRequestStock(10L, missingId));
        }
    }

    // ════════════════════════════════════════════════════════
    //  getNodeStock
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getNodeStock")
    class GetNodeStock {

        @Test
        @DisplayName("should return stock list for existing node")
        void shouldReturnStock() {
            when(nodeRepository.existsById(10L)).thenReturn(true);
            NodeStock ns = new NodeStock();
            ns.setAvailableQuantity(50);
            when(nodeStockRepository.findByNodeId(10L)).thenReturn(List.of(ns));

            List<NodeStock> result = service.getNodeStock(10L);

            assertEquals(1, result.size());
            assertEquals(50, result.get(0).getAvailableQuantity());
        }

        @Test
        @DisplayName("should throw when node not found")
        void shouldThrow_whenNodeNotFound() {
            when(nodeRepository.existsById(999L)).thenReturn(false);

            assertThrows(NotFoundException.class,
                    () -> service.getNodeStock(999L));
        }
    }
}
