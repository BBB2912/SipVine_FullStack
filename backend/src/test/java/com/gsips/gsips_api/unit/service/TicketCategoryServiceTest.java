package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateTicketCategoryDTO;
import com.gsips.gsips_api.entity.TicketCategory;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.TicketCategoryRepository;
import com.gsips.gsips_api.service.impl.TicketCategoryServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketCategoryService — Category Management")
class TicketCategoryServiceTest {

    @Mock TicketCategoryRepository categoryRepo;
    @InjectMocks TicketCategoryServiceImpl categoryService;

    private UUID categoryId;
    private TicketCategory category;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        category = new TicketCategory();
        category.setId(categoryId);
        category.setName("SIP Issues");
    }

    // ── CREATE ────────────────────────────────────────────────────────────────
    @Test @DisplayName("create — success when name is unique")
    void create_success() {
        CreateTicketCategoryDTO dto = new CreateTicketCategoryDTO();
        dto.setName("Account Issues");

        when(categoryRepo.findByName("Account Issues")).thenReturn(Optional.empty());
        when(categoryRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TicketCategory result = categoryService.create(dto);
        assertThat(result.getName()).isEqualTo("Account Issues");
    }

    @Test @DisplayName("create — trims whitespace from name")
    void create_trimsName() {
        CreateTicketCategoryDTO dto = new CreateTicketCategoryDTO();
        dto.setName("  Billing  ");

        when(categoryRepo.findByName("  Billing  ")).thenReturn(Optional.empty());
        when(categoryRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TicketCategory result = categoryService.create(dto);
        assertThat(result.getName()).isEqualTo("Billing");
    }

    @Test @DisplayName("create — throws DuplicateResourceException when name exists")
    void create_duplicate() {
        CreateTicketCategoryDTO dto = new CreateTicketCategoryDTO();
        dto.setName("SIP Issues");

        when(categoryRepo.findByName("SIP Issues")).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> categoryService.create(dto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────
    @Test @DisplayName("getById — returns category when found")
    void getById_found() {
        when(categoryRepo.findById(categoryId)).thenReturn(Optional.of(category));
        assertThat(categoryService.getById(categoryId).getName()).isEqualTo("SIP Issues");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException when missing")
    void getById_notFound() {
        when(categoryRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> categoryService.getById(UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @Test @DisplayName("getAll — returns categories ordered by name")
    void getAll_returnsList() {
        when(categoryRepo.findAllByOrderByNameAsc()).thenReturn(List.of(category));
        assertThat(categoryService.getAll()).hasSize(1);
    }

    @Test @DisplayName("getAll — returns empty list when no categories")
    void getAll_empty() {
        when(categoryRepo.findAllByOrderByNameAsc()).thenReturn(List.of());
        assertThat(categoryService.getAll()).isEmpty();
    }
}
