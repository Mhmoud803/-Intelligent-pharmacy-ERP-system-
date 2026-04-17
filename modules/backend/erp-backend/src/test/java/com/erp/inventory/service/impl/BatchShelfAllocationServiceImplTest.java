package com.erp.inventory.service.impl;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.BatchShelfAllocation;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Shelf;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchShelfAllocationMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.BatchShelfAllocationRepository;
import com.erp.inventory.repository.ShelfRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BatchShelfAllocationServiceImplTest {

    @Mock
    private BatchShelfAllocationRepository allocationRepository;

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private ShelfRepository shelfRepository;

    @Mock
    private BatchShelfAllocationMapper allocationMapper;

    @InjectMocks
    private BatchShelfAllocationServiceImpl service;

    private Batch batch;
    private Shelf shelf;
    private BatchShelfAllocation allocation;
    private BatchShelfAllocationDto allocationDto;

    @BeforeEach
    void setUp() {
        Location location = new Location();
        location.setId(5);
        location.setLocationName("Zone A");

        batch = new Batch();
        batch.setId(100);

        shelf = new Shelf();
        shelf.setId(50);
        shelf.setLocation(location);

        allocation = new BatchShelfAllocation();
        allocation.setId(9);
        allocation.setBatch(batch);
        allocation.setShelf(shelf);
        allocation.setQuantity(20);
        allocation.setThreshold(5);

        allocationDto = new BatchShelfAllocationDto(9, 100, "B-100", 50, 5, "Zone A", 20, 5);
    }

    @Nested
    @DisplayName("getAllocationsByBatch(batchId)")
    class GetAllocationsByBatch {

        @Test
        @DisplayName("returns mapped DTOs for all allocations of a batch")
        void mapsEveryAllocationToDto() {
            when(allocationRepository.findByBatchId(100)).thenReturn(List.of(allocation));
            when(allocationMapper.toDto(allocation)).thenReturn(allocationDto);

            List<BatchShelfAllocationDto> result = service.getAllocationsByBatch(100);

            assertThat(result).containsExactly(allocationDto);
        }

        @Test
        @DisplayName("returns empty list when no allocations exist")
        void returnsEmpty_whenNoAllocations() {
            when(allocationRepository.findByBatchId(404)).thenReturn(List.of());

            assertThat(service.getAllocationsByBatch(404)).isEmpty();
            verifyNoInteractions(allocationMapper);
        }
    }

    @Nested
    @DisplayName("getAllocation(allocationId)")
    class GetAllocation {

        @Test
        @DisplayName("returns DTO when allocation exists")
        void returnsDto_whenFound() {
            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));
            when(allocationMapper.toDto(allocation)).thenReturn(allocationDto);

            assertThat(service.getAllocation(9)).isEqualTo(allocationDto);
        }

        @Test
        @DisplayName("throws NotFoundException with id in message when missing")
        void throwsNotFound_whenMissing() {
            when(allocationRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getAllocation(999))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verifyNoInteractions(allocationMapper);
        }
    }

    @Nested
    @DisplayName("create(batchId, request)")
    class Create {

        @Test
        @DisplayName("persists a new allocation linking the resolved batch and shelf")
        void persistsAllocation() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(50, 15, 3);

            when(batchRepository.findById(100)).thenReturn(Optional.of(batch));
            when(shelfRepository.findById(50)).thenReturn(Optional.of(shelf));
            when(allocationRepository.save(any(BatchShelfAllocation.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(allocationMapper.toDto(any(BatchShelfAllocation.class))).thenReturn(allocationDto);

            service.create(100, request);

            ArgumentCaptor<BatchShelfAllocation> captor = ArgumentCaptor.forClass(BatchShelfAllocation.class);
            verify(allocationRepository).save(captor.capture());
            BatchShelfAllocation persisted = captor.getValue();

            assertThat(persisted.getBatch()).isSameAs(batch);
            assertThat(persisted.getShelf()).isSameAs(shelf);
            assertThat(persisted.getQuantity()).isEqualTo(15);
            assertThat(persisted.getThreshold()).isEqualTo(3);
        }

        @Test
        @DisplayName("throws NotFoundException when batch does not exist and does not query shelf")
        void throwsNotFound_whenBatchMissing() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(50, 15, 3);
            when(batchRepository.findById(404)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(404, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Batch")
                    .hasMessageContaining("404");

            verify(shelfRepository, never()).findById(any());
            verify(allocationRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when shelf does not exist")
        void throwsNotFound_whenShelfMissing() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(404, 10, null);
            when(batchRepository.findById(100)).thenReturn(Optional.of(batch));
            when(shelfRepository.findById(404)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(100, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Shelf")
                    .hasMessageContaining("404");

            verify(allocationRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("update(batchId, allocationId, request)")
    class Update {

        @Test
        @DisplayName("updates quantity and threshold when shelfId is unchanged")
        void updatesQuantityAndThreshold() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(50, 77, 8);

            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));
            when(allocationMapper.toDto(allocation)).thenReturn(allocationDto);

            service.update(100, 9, request);

            verify(shelfRepository, never()).findById(any());
            assertThat(allocation.getShelf()).isSameAs(shelf);
            assertThat(allocation.getQuantity()).isEqualTo(77);
            assertThat(allocation.getThreshold()).isEqualTo(8);
        }

        @Test
        @DisplayName("resolves and moves to the new shelf when shelfId changes")
        void movesToNewShelf_whenShelfIdChanges() {
            Shelf other = new Shelf();
            other.setId(51);
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(51, null, null);

            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));
            when(shelfRepository.findById(51)).thenReturn(Optional.of(other));
            when(allocationMapper.toDto(allocation)).thenReturn(allocationDto);

            service.update(100, 9, request);

            assertThat(allocation.getShelf()).isSameAs(other);
            assertThat(allocation.getQuantity())
                    .as("quantity not in request must remain unchanged")
                    .isEqualTo(20);
        }

        @Test
        @DisplayName("throws NotFoundException when new shelf does not exist")
        void throwsNotFound_whenNewShelfMissing() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(77, null, null);

            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));
            when(shelfRepository.findById(77)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(100, 9, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Shelf")
                    .hasMessageContaining("77");
        }

        @Test
        @DisplayName("throws NotFoundException when allocationId does not exist")
        void throwsNotFound_whenAllocationMissing() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(50, 1, 1);
            when(allocationRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(100, 999, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");
        }

        @Test
        @DisplayName("throws NotFoundException when allocation belongs to a different batch")
        void throwsNotFound_whenBatchMismatch() {
            UpsertBatchShelfAllocationRequest request =
                    new UpsertBatchShelfAllocationRequest(50, 1, 1);

            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));

            assertThatThrownBy(() -> service.update(999, 9, request))
                    .as("allocation.batch.id=100 must not match requested batchId=999")
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(shelfRepository, never()).findById(any());
        }
    }

    @Nested
    @DisplayName("delete(batchId, allocationId)")
    class Delete {

        @Test
        @DisplayName("deletes when allocation exists and batch matches")
        void deletes_whenBatchMatches() {
            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));

            service.delete(100, 9);

            verify(allocationRepository).delete(allocation);
        }

        @Test
        @DisplayName("throws NotFoundException when allocation belongs to a different batch")
        void throwsNotFound_whenBatchMismatch() {
            when(allocationRepository.findById(9)).thenReturn(Optional.of(allocation));

            assertThatThrownBy(() -> service.delete(999, 9))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(allocationRepository, never()).delete(any(BatchShelfAllocation.class));
        }

        @Test
        @DisplayName("throws NotFoundException when allocation does not exist")
        void throwsNotFound_whenAllocationMissing() {
            when(allocationRepository.findById(404)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(100, 404))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("404");

            verify(allocationRepository, never()).delete(any(BatchShelfAllocation.class));
        }
    }
}
