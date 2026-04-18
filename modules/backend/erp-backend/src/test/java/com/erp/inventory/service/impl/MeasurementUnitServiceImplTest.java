package com.erp.inventory.service.impl;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.dto.UpsertMeasurementUnitRequest;
import com.erp.inventory.entity.MeasurementUnit;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.MeasurementUnitMapper;
import com.erp.inventory.repository.MeasurementUnitRepository;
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
class MeasurementUnitServiceImplTest {

    @Mock
    private MeasurementUnitRepository measurementUnitRepository;

    @Mock
    private MeasurementUnitMapper measurementUnitMapper;

    @InjectMocks
    private MeasurementUnitServiceImpl service;

    private MeasurementUnit box;
    private MeasurementUnitDto boxDto;

    @BeforeEach
    void setUp() {
        box = new MeasurementUnit();
        box.setId(1);
        box.setName("Box");
        box.setBaseUnit(Boolean.FALSE);
        box.setConversionFactor(12);
        box.setDescription("Box of 12");
        box.setSymbol("BX");

        boxDto = new MeasurementUnitDto(1, "Box", Boolean.FALSE, 12, "Box of 12", "BX");
    }

    @Nested
    @DisplayName("findAll()")
    class FindAll {

        @Test
        @DisplayName("maps every repository result to a DTO")
        void mapsEveryResultToDto() {
            MeasurementUnit piece = new MeasurementUnit();
            piece.setId(2);
            piece.setName("Piece");
            MeasurementUnitDto pieceDto = new MeasurementUnitDto(2, "Piece", Boolean.TRUE, 1, null, "PC");

            when(measurementUnitRepository.findAll()).thenReturn(List.of(box, piece));
            when(measurementUnitMapper.toDto(box)).thenReturn(boxDto);
            when(measurementUnitMapper.toDto(piece)).thenReturn(pieceDto);

            List<MeasurementUnitDto> result = service.findAll();

            assertThat(result).containsExactly(boxDto, pieceDto);
        }

        @Test
        @DisplayName("returns empty list when repository is empty")
        void returnsEmpty_whenNoUnits() {
            when(measurementUnitRepository.findAll()).thenReturn(List.of());

            assertThat(service.findAll()).isEmpty();
            verifyNoInteractions(measurementUnitMapper);
        }
    }

    @Nested
    @DisplayName("create(request)")
    class Create {

        @Test
        @DisplayName("persists a new unit copying every field from the request")
        void persistsAllFields() {
            UpsertMeasurementUnitRequest request = new UpsertMeasurementUnitRequest(
                    "Carton", Boolean.FALSE, 24, "Carton of 24 boxes", "CT");

            when(measurementUnitRepository.save(any(MeasurementUnit.class))).thenAnswer(inv -> {
                MeasurementUnit saved = inv.getArgument(0);
                saved.setId(99);
                return saved;
            });
            when(measurementUnitMapper.toDto(any(MeasurementUnit.class))).thenReturn(boxDto);

            service.create(request);

            ArgumentCaptor<MeasurementUnit> captor = ArgumentCaptor.forClass(MeasurementUnit.class);
            verify(measurementUnitRepository).save(captor.capture());
            MeasurementUnit persisted = captor.getValue();

            assertThat(persisted.getName()).isEqualTo("Carton");
            assertThat(persisted.getBaseUnit()).isFalse();
            assertThat(persisted.getConversionFactor()).isEqualTo(24);
            assertThat(persisted.getDescription()).isEqualTo("Carton of 24 boxes");
            assertThat(persisted.getSymbol())
                    .as("symbol must be copied from request.code()")
                    .isEqualTo("CT");
        }

        @Test
        @DisplayName("returns the DTO produced by the mapper")
        void returnsMappedDto() {
            UpsertMeasurementUnitRequest request = new UpsertMeasurementUnitRequest(
                    "Box", Boolean.FALSE, 12, "desc", "BX");
            when(measurementUnitRepository.save(any(MeasurementUnit.class))).thenAnswer(inv -> inv.getArgument(0));
            when(measurementUnitMapper.toDto(any(MeasurementUnit.class))).thenReturn(boxDto);

            assertThat(service.create(request)).isEqualTo(boxDto);
        }
    }

    @Nested
    @DisplayName("getMeasurementUnit(id)")
    class GetMeasurementUnit {

        @Test
        @DisplayName("returns DTO when unit exists")
        void returnsDto_whenFound() {
            when(measurementUnitRepository.findById(1)).thenReturn(Optional.of(box));
            when(measurementUnitMapper.toDto(box)).thenReturn(boxDto);

            assertThat(service.getMeasurementUnit(1)).isEqualTo(boxDto);
        }

        @Test
        @DisplayName("throws NotFoundException with id in message when missing")
        void throwsNotFound_whenMissing() {
            when(measurementUnitRepository.findById(404)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getMeasurementUnit(404))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("404");

            verifyNoInteractions(measurementUnitMapper);
        }
    }

    @Nested
    @DisplayName("update(id, request)")
    class Update {

        @Test
        @DisplayName("applies all fields from request to the existing entity")
        void updatesAllFields() {
            UpsertMeasurementUnitRequest request = new UpsertMeasurementUnitRequest(
                    "BoxV2", Boolean.TRUE, 24, "New desc", "BV2");

            when(measurementUnitRepository.findById(1)).thenReturn(Optional.of(box));
            when(measurementUnitRepository.save(any(MeasurementUnit.class))).thenAnswer(inv -> inv.getArgument(0));
            when(measurementUnitMapper.toDto(any(MeasurementUnit.class))).thenReturn(boxDto);

            service.update(1, request);

            assertThat(box.getName()).isEqualTo("BoxV2");
            assertThat(box.getBaseUnit()).isTrue();
            assertThat(box.getConversionFactor()).isEqualTo(24);
            assertThat(box.getDescription()).isEqualTo("New desc");
            assertThat(box.getSymbol()).isEqualTo("BV2");
        }

        @Test
        @DisplayName("throws NotFoundException when unit does not exist")
        void throwsNotFound_whenMissing() {
            UpsertMeasurementUnitRequest request = new UpsertMeasurementUnitRequest(
                    "X", Boolean.FALSE, 1, null, "X");
            when(measurementUnitRepository.findById(404)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(404, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("404");

            verify(measurementUnitRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("delete(id)")
    class Delete {

        @Test
        @DisplayName("deletes when the unit exists")
        void deletes_whenExists() {
            when(measurementUnitRepository.existsById(1)).thenReturn(true);

            service.delete(1);

            verify(measurementUnitRepository).deleteById(1);
        }

        @Test
        @DisplayName("throws NotFoundException when missing and does not call deleteById")
        void throwsNotFound_whenMissing() {
            when(measurementUnitRepository.existsById(404)).thenReturn(false);

            assertThatThrownBy(() -> service.delete(404))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("404");

            verify(measurementUnitRepository, never()).deleteById(any());
        }
    }
}
