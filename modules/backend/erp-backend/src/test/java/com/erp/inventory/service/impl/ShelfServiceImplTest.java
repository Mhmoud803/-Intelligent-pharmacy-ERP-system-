package com.erp.inventory.service.impl;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Shelf;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.ShelfMapper;
import com.erp.inventory.repository.LocationRepository;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShelfServiceImplTest {

    @Mock
    private ShelfRepository shelfRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private ShelfMapper shelfMapper;

    @InjectMocks
    private ShelfServiceImpl service;

    private Location storeRoom;
    private Shelf shelfA;
    private ShelfDto shelfADto;

    private UUID storeRoomId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();
    private UUID newLocationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        storeRoom = new Location();
        storeRoom.setId(storeRoomId);
        storeRoom.setLocationName("Store Room A");

        shelfA = new Shelf();
        shelfA.setId(100);
        shelfA.setLocation(storeRoom);
        shelfA.setOnHandQty(50);
        shelfA.setDispatchMethod("FIFO");

        shelfADto = new ShelfDto(100, storeRoomId, "Store Room A", 50, "FIFO");
    }

    @Nested
    @DisplayName("getShelvesByLocation(locationId)")
    class GetShelvesByLocation {

        @Test
        @DisplayName("returns mapped DTO list for the location")
        void returnsMappedList() {
            when(shelfRepository.findByLocationId(storeRoomId)).thenReturn(List.of(shelfA));
            when(shelfMapper.toDto(shelfA)).thenReturn(shelfADto);

            List<ShelfDto> result = service.getShelvesByLocation(storeRoomId);

            assertThat(result).containsExactly(shelfADto);
        }

        @Test
        @DisplayName("returns empty list when no shelves at location")
        void returnsEmpty_whenNone() {
            when(shelfRepository.findByLocationId(missingId)).thenReturn(List.of());

            assertThat(service.getShelvesByLocation(missingId)).isEmpty();
            verifyNoInteractions(shelfMapper);
        }
    }

    @Nested
    @DisplayName("getShelf(shelfId)")
    class GetShelf {

        @Test
        @DisplayName("returns mapped DTO when shelf exists")
        void returnsDto_whenFound() {
            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));
            when(shelfMapper.toDto(shelfA)).thenReturn(shelfADto);

            assertThat(service.getShelf(100)).isEqualTo(shelfADto);
        }

        @Test
        @DisplayName("throws NotFoundException with id in message when missing")
        void throwsNotFound_whenMissing() {
            when(shelfRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getShelf(999))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verifyNoInteractions(shelfMapper);
        }
    }

    @Nested
    @DisplayName("create(locationId, request)")
    class Create {

        @Test
        @DisplayName("creates a shelf bound to the resolved location")
        void createsShelf_withResolvedLocation() {
            UpsertShelfRequest request = new UpsertShelfRequest(null, 25, "LIFO");

            when(locationRepository.findById(storeRoomId)).thenReturn(Optional.of(storeRoom));
            when(shelfRepository.save(any(Shelf.class))).thenAnswer(inv -> {
                Shelf saved = inv.getArgument(0);
                saved.setId(200);
                return saved;
            });
            when(shelfMapper.toDto(any(Shelf.class))).thenReturn(shelfADto);

            service.create(storeRoomId, request);

            ArgumentCaptor<Shelf> captor = ArgumentCaptor.forClass(Shelf.class);
            verify(shelfRepository).save(captor.capture());
            Shelf persisted = captor.getValue();

            assertThat(persisted.getLocation()).isSameAs(storeRoom);
            assertThat(persisted.getOnHandQty()).isEqualTo(25);
            assertThat(persisted.getDispatchMethod()).isEqualTo("LIFO");
        }

        @Test
        @DisplayName("throws NotFoundException when target location does not exist")
        void throwsNotFound_whenLocationMissing() {
            UpsertShelfRequest request = new UpsertShelfRequest(null, 10, "FIFO");
            when(locationRepository.findById(missingId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(missingId, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(missingId.toString());

            verify(shelfRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("update(shelfId, request)")
    class Update {

        @Test
        @DisplayName("moves shelf to a new location when locationId changes")
        void movesLocation_whenChanged() {
            Location newLocation = new Location();
            newLocation.setId(newLocationId);
            UpsertShelfRequest request = new UpsertShelfRequest(newLocationId, null, null);

            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));
            when(locationRepository.findById(newLocationId)).thenReturn(Optional.of(newLocation));
            when(shelfMapper.toDto(shelfA)).thenReturn(shelfADto);

            service.update(100, request);

            assertThat(shelfA.getLocation()).isSameAs(newLocation);
        }

        @Test
        @DisplayName("does not re-query the location when locationId equals the current one")
        void skipsLocationLookup_whenSameId() {
            UpsertShelfRequest request = new UpsertShelfRequest(storeRoomId, 77, "FEFO");

            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));
            when(shelfMapper.toDto(shelfA)).thenReturn(shelfADto);

            service.update(100, request);

            verify(locationRepository, never()).findById(any());
            assertThat(shelfA.getLocation()).isSameAs(storeRoom);
            assertThat(shelfA.getOnHandQty()).isEqualTo(77);
            assertThat(shelfA.getDispatchMethod()).isEqualTo("FEFO");
        }

        @Test
        @DisplayName("applies only non-null fields")
        void onlyAppliesNonNullFields() {
            UpsertShelfRequest request = new UpsertShelfRequest(null, null, null);

            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));
            when(shelfMapper.toDto(shelfA)).thenReturn(shelfADto);

            service.update(100, request);

            assertThat(shelfA.getLocation()).isSameAs(storeRoom);
            assertThat(shelfA.getOnHandQty()).isEqualTo(50);
            assertThat(shelfA.getDispatchMethod()).isEqualTo("FIFO");
        }

        @Test
        @DisplayName("throws NotFoundException when shelf does not exist")
        void throwsNotFound_whenShelfMissing() {
            UpsertShelfRequest request = new UpsertShelfRequest(null, null, null);
            when(shelfRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(999, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");
        }

        @Test
        @DisplayName("throws NotFoundException when new locationId does not exist")
        void throwsNotFound_whenNewLocationMissing() {
            UpsertShelfRequest request = new UpsertShelfRequest(newLocationId, null, null);
            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));
            when(locationRepository.findById(newLocationId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(100, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(newLocationId.toString());
        }
    }

    @Nested
    @DisplayName("delete(shelfId)")
    class Delete {

        @Test
        @DisplayName("deletes shelf when found")
        void deletes_whenFound() {
            when(shelfRepository.findById(100)).thenReturn(Optional.of(shelfA));

            service.delete(100);

            verify(shelfRepository).delete(shelfA);
        }

        @Test
        @DisplayName("throws NotFoundException when shelf missing and does not delete")
        void throwsNotFound_whenMissing() {
            when(shelfRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(999))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(shelfRepository, never()).delete(any(Shelf.class));
        }
    }
}
