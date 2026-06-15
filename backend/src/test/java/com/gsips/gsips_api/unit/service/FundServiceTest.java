package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Fund;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.FundRepository;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import com.gsips.gsips_api.service.impl.FundServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("FundService — Fund Catalogue Management")
class FundServiceTest {

    @Mock FundRepository  fundRepo;
    @Mock AuditLogService auditLogService;
    @InjectMocks FundServiceImpl fundService;

    private UUID   fundId;
    private Fund   fund;

    @BeforeEach
    void setUp() {
        fundId = UUID.randomUUID();
        fund = new Fund();
        fund.setId(fundId);
        fund.setAmfiSchemeCode("120504");
        fund.setAmfiSchemeName("HDFC Large Cap Fund");
        fund.setFundType("equity");
        fund.setCurrentNav(new BigDecimal("352.32"));
        fund.setCurrentNavDate(LocalDate.now());
        fund.setActive(true);
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("create — saves fund and returns it")
    void create_success() {
        CreateFundDTO dto = new CreateFundDTO();
        dto.setAmfiSchemeCode("120504");
        dto.setAmfiSchemeName("HDFC Large Cap Fund");
        dto.setFundType("equity");

        when(fundRepo.existsByAmfiSchemeCode("120504")).thenReturn(false);
        when(fundRepo.save(any())).thenReturn(fund);
        when(auditLogService.log(any())).thenReturn(null);

        Fund result = fundService.create(dto);
        assertThat(result.getAmfiSchemeName()).isEqualTo("HDFC Large Cap Fund");
        assertThat(result.isActive()).isTrue();
    }

    @Test @DisplayName("create — duplicate AMFI code throws DuplicateResourceException")
    void create_duplicate() {
        CreateFundDTO dto = new CreateFundDTO();
        dto.setAmfiSchemeCode("120504");
        dto.setAmfiSchemeName("Duplicate Fund");
        dto.setFundType("equity");

        when(fundRepo.existsByAmfiSchemeCode("120504")).thenReturn(true);
        assertThatThrownBy(() -> fundService.create(dto))
            .isInstanceOf(DuplicateResourceException.class);
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────

    @Test @DisplayName("getById — returns fund")
    void getById_found() {
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        assertThat(fundService.getById(fundId).getAmfiSchemeName())
            .isEqualTo("HDFC Large Cap Fund");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException")
    void getById_notFound() {
        when(fundRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> fundService.getById(UUID.randomUUID()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET ACTIVE ────────────────────────────────────────────────────────────

    @Test @DisplayName("getActive — returns active funds")
    void getActive() {
        when(fundRepo.findByIsActiveTrueOrderByAmfiSchemeNameAsc())
            .thenReturn(List.of(fund));
        assertThat(fundService.getAllActive()).hasSize(1);
    }

    // ── SET ACTIVE ────────────────────────────────────────────────────────────

    @Test @DisplayName("setActive false — deactivates fund")
    void setActive_deactivate() {
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(auditLogService.log(any())).thenReturn(null);

        SetActiveDTO dto = new SetActiveDTO();
        dto.setActive(false);
        fundService.setActive(fundId, dto);

        verify(fundRepo).setActive(fundId, false);
    }

    @Test @DisplayName("setActive true — activates fund")
    void setActive_activate() {
        fund.setActive(false);
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(auditLogService.log(any())).thenReturn(null);

        SetActiveDTO dto = new SetActiveDTO();
        dto.setActive(true);
        fundService.setActive(fundId, dto);

        verify(fundRepo).setActive(fundId, true);
    }
}
