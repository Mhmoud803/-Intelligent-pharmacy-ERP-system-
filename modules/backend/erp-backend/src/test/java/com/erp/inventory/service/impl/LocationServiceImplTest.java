package com.erp.inventory.service.impl;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.LocationMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocationServiceImplTest {

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private LocationMapper locationMapper;

    @InjectMocks
    private LocationServiceImpl service;

    private Location warehouse;
    private LocationDto warehouseDto;
    
    private UUID warehouseId = UUID.randomUUID();
    private UUID parentId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();
    private UUID newParentId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        warehouse = new Location();
        warehouse.setId(warehouseId);
        warehouse.setLocationName("Main Warehouse");
        warehouse.setLocationType(LocationType.WAREHOUSE);
        warehouse.setStatus(LocationStatus.ACTIVE);
        warehouse.setIsDirectToMain(Boolean.TRUE);

        warehouseDto = new LocationDto(warehouseId, "Main Warehouse", LocationType.WAREHOUSE,
                null, null, Boolean.TRUE, null, LocationStatus.ACTIVE);
    }

    @Nested
    @DisplayName("search(type, status)")
    class Search {

        @Test
        @DisplayName("delegates to findAll(spec) and maps each result to a DTO")
        @SuppressWarnings("unchecked")
        void delegatesToFindAllWithSpec() {
            when(locationRepository.findAll(any(Specification.class)))
                    .thenReturn(List.of(warehouse));
            when(locationMapper.toDto(warehouse)).thenReturn(warehouseDto);

            List<LocationDto> result = service.search(LocationType.WAREHOUSE, LocationStatus.ACTIVE);

            assertThat(result).containsExactly(warehouseDto);
            verify(locationRepository).findAll(any(Specification.class));
        }

        @Test
        @DisplayName("returns empty list when no locations match")
        @SuppressWarnings("unchecked")
        void returnsEmptyList() {
            when(locationRepository.findAll(any(Specification.class))).thenReturn(List.of());

            List<LocationDto> result = service.search(null, null);

            assertThat(result).isEmpty();
            verifyNoInteractions(locationMapper);
        }
    }

    @Nested
    @DisplayName("create(request)")
    class Create {

        @Test
        @DisplayName("persists a root location and defaults status to ACTIVE when null")
        void createsRoot_defaultingStatus() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    "New Branch", LocationType.BRANCH, null, Boolean.FALSE, "Addr", null);

            when(locationRepository.save(any(Location.class))).thenAnswer(inv -> {
                Location saved = inv.getArgument(0);
                saved.setId(UUID.randomUUID());
                return saved;
            });
            when(locationMapper.toDto(any(Location.class))).thenReturn(warehouseDto);

            service.create(request);

            ArgumentCaptor<Location> captor = ArgumentCaptor.forClass(Location.class);
            verify(locationRepository).save(captor.capture());
            Location persisted = captor.getValue();

            assertThat(persisted.getLocationName()).isEqualTo("New Branch");
            assertThat(persisted.getLocationType()).isEqualTo(LocationType.BRANCH);
            assertThat(persisted.getStatus())
                    .as("status should default to ACTIVE when request.status() is null")
                    .isEqualTo(LocationStatus.ACTIVE);
            assertThat(persisted.getParentLocation()).isNull();
        }

        @Test
        @DisplayName("respects an explicit non-null status")
        void respectsExplicitStatus() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    "Closed Branch", LocationType.BRANCH, null, Boolean.FALSE, null, LocationStatus.CLOSED);

            when(locationRepository.save(any(Location.class))).thenAnswer(inv -> inv.getArgument(0));
            when(locationMapper.toDto(any(Location.class))).thenReturn(warehouseDto);

            service.create(request);

            ArgumentCaptor<Location> captor = ArgumentCaptor.forClass(Location.class);
            verify(locationRepository).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(LocationStatus.CLOSED);
        }

        @Test
        @DisplayName("resolves and sets parent when parentLocationId is provided")
        void resolvesParent() {
            Location parent = new Location();
            parent.setId(parentId);
            parent.setLocationName("HQ");

            UpsertLocationRequest request = new UpsertLocationRequest(
                    "Child", LocationType.ZONE, parentId, null, null, null);

            when(locationRepository.findById(parentId)).thenReturn(Optional.of(parent));
            when(locationRepository.save(any(Location.class))).thenAnswer(inv -> inv.getArgument(0));
            when(locationMapper.toDto(any(Location.class))).thenReturn(warehouseDto);

            service.create(request);

            ArgumentCaptor<Location> captor = ArgumentCaptor.forClass(Location.class);
            verify(locationRepository).save(captor.capture());
            assertThat(captor.getValue().getParentLocation()).isSameAs(parent);
        }

        @Test
        @DisplayName("throws NotFoundException when parentLocationId does not exist")
        void throwsWhenParentMissing() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    "Orphan", LocationType.ZONE, missingId, null, null, null);

            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Parent")
                    .hasMessageContaining(missingId.toString());

            verify(locationRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getLocation(id)")
    class GetLocation {

        @Test
        @DisplayName("returns DTO when found")
        void returnsDto_whenFound() {
            when(locationRepository.findById(warehouseId)).thenReturn(Optional.of(warehouse));
            when(locationMapper.toDto(warehouse)).thenReturn(warehouseDto);

            assertThat(service.getLocation(warehouseId)).isEqualTo(warehouseDto);
        }

        @Test
        @DisplayName("throws NotFoundException with id in message when missing")
        void throwsNotFound_whenMissing() {
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getLocation(missingId))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verifyNoInteractions(locationMapper);
        }
    }

    @Nested
    @DisplayName("update(id, request)")
    class Update {

        @Test
        @DisplayName("updates only provided non-null fields")
        void updatesOnlyProvidedFields() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    "Renamed", null, null, null, null, null);

            when(locationRepository.findById(warehouseId)).thenReturn(Optional.of(warehouse));
            when(locationRepository.save(any(Location.class))).thenAnswer(inv -> inv.getArgument(0));
            when(locationMapper.toDto(any(Location.class))).thenReturn(warehouseDto);

            service.update(warehouseId, request);

            assertThat(warehouse.getLocationName()).isEqualTo("Renamed");
            assertThat(warehouse.getLocationType())
                    .as("type must not change when request.locationType() is null")
                    .isEqualTo(LocationType.WAREHOUSE);
            assertThat(warehouse.getStatus()).isEqualTo(LocationStatus.ACTIVE);
        }

        @Test
        @DisplayName("resolves and replaces parent when parentLocationId is non-null")
        void replacesParent_whenProvided() {
            Location newParent = new Location();
            newParent.setId(newParentId);

            UpsertLocationRequest request = new UpsertLocationRequest(
                    null, null, newParentId, null, null, null);

            when(locationRepository.findById(warehouseId)).thenReturn(Optional.of(warehouse));
            when(locationRepository.findById(newParentId)).thenReturn(Optional.of(newParent));
            when(locationRepository.save(any(Location.class))).thenAnswer(inv -> inv.getArgument(0));
            when(locationMapper.toDto(any(Location.class))).thenReturn(warehouseDto);

            service.update(warehouseId, request);

            assertThat(warehouse.getParentLocation()).isSameAs(newParent);
            verify(locationRepository, times(2)).findById(any());
        }

        @Test
        @DisplayName("throws NotFoundException when resolving a non-existent new parent")
        void throwsNotFound_whenNewParentMissing() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    null, null, missingId, null, null, null);

            when(locationRepository.findById(warehouseId)).thenReturn(Optional.of(warehouse));
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(warehouseId, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verify(locationRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when location to update does not exist")
        void throwsNotFound_whenLocationMissing() {
            UpsertLocationRequest request = new UpsertLocationRequest(
                    "X", null, null, null, null, null);
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(missingId, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verify(locationRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("delete(id)")
    class Delete {

        @Test
        @DisplayName("deletes entity when found")
        void deletes_whenFound() {
            when(locationRepository.findById(warehouseId)).thenReturn(Optional.of(warehouse));

            service.delete(warehouseId);

            verify(locationRepository).delete(warehouse);
        }

        @Test
        @DisplayName("throws NotFoundException when missing and does not delete")
        void throwsNotFound_whenMissing() {
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(missingId))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verify(locationRepository, never()).delete(any(Location.class));
        }
    }
}
