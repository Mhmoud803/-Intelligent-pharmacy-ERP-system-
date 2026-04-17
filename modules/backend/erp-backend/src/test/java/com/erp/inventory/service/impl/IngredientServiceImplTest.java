package com.erp.inventory.service.impl;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.dto.UpsertIngredientRequest;
import com.erp.inventory.entity.Ingredient;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.IngredientMapper;
import com.erp.inventory.repository.IngredientRepository;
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
class IngredientServiceImplTest {

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private IngredientMapper ingredientMapper;

    @InjectMocks
    private IngredientServiceImpl service;

    private Ingredient paracetamol;
    private IngredientDto paracetamolDto;

    @BeforeEach
    void setUp() {
        paracetamol = new Ingredient();
        paracetamol.setId(1);
        paracetamol.setName("Paracetamol");
        paracetamol.setDescription("Analgesic");
        paracetamol.setActive(Boolean.TRUE);

        paracetamolDto = new IngredientDto(1, "Paracetamol", "Analgesic", Boolean.TRUE);
    }

    @Nested
    @DisplayName("search(name, active)")
    class Search {

        @Test
        @DisplayName("returns findAll() when name is blank and active is null")
        void returnsAll_whenBothFiltersAbsent() {
            when(ingredientRepository.findAll()).thenReturn(List.of(paracetamol));
            when(ingredientMapper.toDto(paracetamol)).thenReturn(paracetamolDto);

            List<IngredientDto> result = service.search(null, null);

            assertThat(result).containsExactly(paracetamolDto);
            verify(ingredientRepository).findAll();
            verify(ingredientRepository, never()).findByNameContainingIgnoreCase(any());
            verify(ingredientRepository, never()).findByNameContainingIgnoreCaseAndActive(any(), any());
        }

        @Test
        @DisplayName("returns findAll() when name is empty string and active is null")
        void returnsAll_whenNameEmptyString() {
            when(ingredientRepository.findAll()).thenReturn(List.of());

            List<IngredientDto> result = service.search("", null);

            assertThat(result).isEmpty();
            verify(ingredientRepository).findAll();
        }

        @Test
        @DisplayName("uses name-only filter when only name is present")
        void usesNameOnlyFilter() {
            when(ingredientRepository.findByNameContainingIgnoreCase("para"))
                    .thenReturn(List.of(paracetamol));
            when(ingredientMapper.toDto(paracetamol)).thenReturn(paracetamolDto);

            List<IngredientDto> result = service.search("para", null);

            assertThat(result).hasSize(1);
            verify(ingredientRepository).findByNameContainingIgnoreCase("para");
            verify(ingredientRepository, never()).findAll();
        }

        @Test
        @DisplayName("uses combined filter when active is present, passing empty string for null name")
        void usesCombinedFilter_nullNameBecomesEmpty() {
            when(ingredientRepository.findByNameContainingIgnoreCaseAndActive("", Boolean.TRUE))
                    .thenReturn(List.of(paracetamol));
            when(ingredientMapper.toDto(paracetamol)).thenReturn(paracetamolDto);

            List<IngredientDto> result = service.search(null, Boolean.TRUE);

            assertThat(result).containsExactly(paracetamolDto);
            verify(ingredientRepository).findByNameContainingIgnoreCaseAndActive("", Boolean.TRUE);
        }

        @Test
        @DisplayName("uses combined filter when both name and active are present")
        void usesCombinedFilter_whenBothPresent() {
            when(ingredientRepository.findByNameContainingIgnoreCaseAndActive("para", Boolean.FALSE))
                    .thenReturn(List.of());

            List<IngredientDto> result = service.search("para", Boolean.FALSE);

            assertThat(result).isEmpty();
            verify(ingredientRepository).findByNameContainingIgnoreCaseAndActive("para", Boolean.FALSE);
        }
    }

    @Nested
    @DisplayName("create(request)")
    class Create {

        @Test
        @DisplayName("persists a new ingredient and defaults active to TRUE when null")
        void defaultsActiveToTrue_whenNull() {
            UpsertIngredientRequest request = new UpsertIngredientRequest("Ibuprofen", "NSAID", null);

            when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> {
                Ingredient saved = inv.getArgument(0);
                saved.setId(42);
                return saved;
            });
            when(ingredientMapper.toDto(any(Ingredient.class)))
                    .thenReturn(new IngredientDto(42, "Ibuprofen", "NSAID", Boolean.TRUE));

            IngredientDto result = service.create(request);

            assertThat(result.id()).isEqualTo(42);
            assertThat(result.active()).isTrue();

            ArgumentCaptor<Ingredient> captor = ArgumentCaptor.forClass(Ingredient.class);
            verify(ingredientRepository).save(captor.capture());
            Ingredient persisted = captor.getValue();
            assertThat(persisted.getName()).isEqualTo("Ibuprofen");
            assertThat(persisted.getDescription()).isEqualTo("NSAID");
            assertThat(persisted.getActive())
                    .as("active should default to TRUE when caller passed null")
                    .isTrue();
        }

        @Test
        @DisplayName("respects an explicit active=false")
        void respectsExplicitActiveFalse() {
            UpsertIngredientRequest request = new UpsertIngredientRequest("Codeine", null, Boolean.FALSE);
            when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> inv.getArgument(0));
            when(ingredientMapper.toDto(any(Ingredient.class)))
                    .thenReturn(new IngredientDto(null, "Codeine", null, Boolean.FALSE));

            service.create(request);

            ArgumentCaptor<Ingredient> captor = ArgumentCaptor.forClass(Ingredient.class);
            verify(ingredientRepository).save(captor.capture());
            assertThat(captor.getValue().getActive()).isFalse();
        }
    }

    @Nested
    @DisplayName("getIngredient(id)")
    class GetIngredient {

        @Test
        @DisplayName("returns DTO when ingredient exists")
        void returnsDto_whenFound() {
            when(ingredientRepository.findById(1)).thenReturn(Optional.of(paracetamol));
            when(ingredientMapper.toDto(paracetamol)).thenReturn(paracetamolDto);

            assertThat(service.getIngredient(1)).isEqualTo(paracetamolDto);
        }

        @Test
        @DisplayName("throws NotFoundException with id in message when missing")
        void throwsNotFound_whenMissing() {
            when(ingredientRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getIngredient(999))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verifyNoInteractions(ingredientMapper);
        }
    }

    @Nested
    @DisplayName("update(id, request)")
    class Update {

        @Test
        @DisplayName("applies all fields and leaves active unchanged when null")
        void updatesFields_keepingActive_whenNull() {
            UpsertIngredientRequest request = new UpsertIngredientRequest(
                    "Paracetamol Extra", "Updated desc", null);

            when(ingredientRepository.findById(1)).thenReturn(Optional.of(paracetamol));
            when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> inv.getArgument(0));
            when(ingredientMapper.toDto(any(Ingredient.class)))
                    .thenReturn(new IngredientDto(1, "Paracetamol Extra", "Updated desc", Boolean.TRUE));

            IngredientDto result = service.update(1, request);

            assertThat(paracetamol.getName()).isEqualTo("Paracetamol Extra");
            assertThat(paracetamol.getDescription()).isEqualTo("Updated desc");
            assertThat(paracetamol.getActive())
                    .as("active must remain unchanged when request.active() is null")
                    .isTrue();
            assertThat(result.name()).isEqualTo("Paracetamol Extra");
        }

        @Test
        @DisplayName("applies active=false when explicitly provided")
        void flipsActive_whenExplicit() {
            UpsertIngredientRequest request = new UpsertIngredientRequest("P", null, Boolean.FALSE);
            when(ingredientRepository.findById(1)).thenReturn(Optional.of(paracetamol));
            when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(inv -> inv.getArgument(0));
            when(ingredientMapper.toDto(any(Ingredient.class))).thenReturn(paracetamolDto);

            service.update(1, request);

            assertThat(paracetamol.getActive()).isFalse();
        }

        @Test
        @DisplayName("throws NotFoundException when ingredient does not exist")
        void throwsNotFound_whenMissing() {
            UpsertIngredientRequest request = new UpsertIngredientRequest("X", null, null);
            when(ingredientRepository.findById(42)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(42, request))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("42");

            verify(ingredientRepository, never()).save(any());
            verifyNoInteractions(ingredientMapper);
        }
    }

    @Nested
    @DisplayName("delete(id)")
    class Delete {

        @Test
        @DisplayName("deletes when ingredient exists")
        void deletes_whenExists() {
            when(ingredientRepository.existsById(1)).thenReturn(true);

            service.delete(1);

            verify(ingredientRepository).deleteById(1);
        }

        @Test
        @DisplayName("throws NotFoundException when ingredient does not exist and does not call deleteById")
        void throwsNotFound_whenMissing() {
            when(ingredientRepository.existsById(999)).thenReturn(false);

            assertThatThrownBy(() -> service.delete(999))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(ingredientRepository, never()).deleteById(any());
        }
    }
}
