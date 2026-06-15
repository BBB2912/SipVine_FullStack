package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipStatusDTO;
import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.SipRepository;
import com.gsips.gsips_api.service.interfaces.SipNavLogService;
import com.gsips.gsips_api.service.impl.SipServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("SipService — SIP Lifecycle Management")
class SipServiceTest {

    @Mock SipRepository     sipRepo;
    @Mock AccountRepository accountRepo;
    @Mock SipNavLogService  navLogService;
    @InjectMocks SipServiceImpl sipService;

    private Sip     sip;
    private Account account;
    private UUID    sipId;
    private UUID    accountId;

    @BeforeEach
    void setUp() {
        sipId     = UUID.randomUUID();
        accountId = UUID.randomUUID();
        account   = new Account();
        account.setId(accountId);
        account.setStatus("active");
        sip = new Sip();
        sip.setId(sipId);
        sip.setAccountId(accountId);
        sip.setSipType("regular");
        sip.setMonthlyAmount(new BigDecimal("5000"));
        sip.setSipDay(5);
        sip.setStatus("active");
        sip.setStartDate(LocalDate.now());
        sip.setRowVersion(0);
    }

    // ── CREATE ────────────────────────────────────────────────────────────────
    @Test @DisplayName("create — success")
    void create_success() {
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        when(sipRepo.save(any())).thenReturn(sip);
        assertThat(sipService.create(buildDTO())).isNotNull();
    }

    @Test @DisplayName("create — throws when sipDay < 1")
    void create_sipDayTooLow() {
        CreateSipDTO dto = buildDTO();
        dto.setSipDay(0);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        assertThatThrownBy(() -> sipService.create(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("1 and 28");
    }

    @Test @DisplayName("create — throws when sipDay > 28")
    void create_sipDayTooHigh() {
        CreateSipDTO dto = buildDTO();
        dto.setSipDay(29);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        assertThatThrownBy(() -> sipService.create(dto))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("create — throws when no fund and no fundNameOverride")
    void create_noFund() {
        CreateSipDTO dto = buildDTO();
        dto.setFundId(null);
        dto.setFundNameOverride(null);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        assertThatThrownBy(() -> sipService.create(dto))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("create — throws when monthlyAmount is zero")
    void create_zeroAmount() {
        CreateSipDTO dto = buildDTO();
        dto.setMonthlyAmount(BigDecimal.ZERO);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        assertThatThrownBy(() -> sipService.create(dto))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("create — throws step_up without stepUpPct")
    void create_stepUpWithoutPct() {
        CreateSipDTO dto = buildDTO();
        dto.setSipType("step_up");
        dto.setStepUpPct(null);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        assertThatThrownBy(() -> sipService.create(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Step-up");
    }

    @Test @DisplayName("create — throws when account not found")
    void create_accountNotFound() {
        when(accountRepo.findById(accountId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> sipService.create(buildDTO()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("create — fundNameOverride allowed without fundId")
    void create_fundNameOverride() {
        CreateSipDTO dto = buildDTO();
        dto.setFundId(null);
        dto.setFundNameOverride("HDFC External");
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        when(sipRepo.save(any())).thenReturn(sip);
        assertThatCode(() -> sipService.create(dto)).doesNotThrowAnyException();
    }

    // ── READ ──────────────────────────────────────────────────────────────────
    @Test @DisplayName("getById — returns SIP")
    void getById_found() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        assertThat(sipService.getById(sipId).getId()).isEqualTo(sipId);
    }

    @Test @DisplayName("getById — throws when not found")
    void getById_notFound() {
        when(sipRepo.findByIdAndDeletedAtIsNull(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> sipService.getById(sipId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("getByAccount — returns investor's SIPs")
    void getByAccount() {
        when(sipRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId))
                .thenReturn(List.of(sip));
        assertThat(sipService.getByAccount(accountId)).hasSize(1);
    }

    @Test @DisplayName("getByIdForAccount — throws if SIP belongs to someone else")
    void getByIdForAccount_wrongOwner() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        assertThatThrownBy(() -> sipService.getByIdForAccount(sipId, UUID.randomUUID()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not belong");
    }

    // ── STATUS TRANSITIONS ────────────────────────────────────────────────────
    @Test @DisplayName("pause — active SIP transitions to paused")
    void pause_success() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(sipRepo.updateStatus(sipId, "paused", 0)).thenReturn(1);
        assertThatCode(() -> sipService.pause(sipId)).doesNotThrowAnyException();
    }

    @Test @DisplayName("pause — throws when already paused")
    void pause_alreadyPaused() {
        sip.setStatus("paused");
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        assertThatThrownBy(() -> sipService.pause(sipId))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("pause — throws StaleVersionException on concurrent edit")
    void pause_stale() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(sipRepo.updateStatus(any(), any(), anyInt())).thenReturn(0);
        assertThatThrownBy(() -> sipService.pause(sipId))
                .isInstanceOf(StaleVersionException.class);
    }

    @Test @DisplayName("resume — paused SIP transitions to active")
    void resume_success() {
        sip.setStatus("paused");
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(sipRepo.updateStatus(sipId, "active", 0)).thenReturn(1);
        assertThatCode(() -> sipService.resume(sipId)).doesNotThrowAnyException();
    }

    @Test @DisplayName("resume — throws when SIP is not paused")
    void resume_notPaused() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        assertThatThrownBy(() -> sipService.resume(sipId))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("cancel — throws when already cancelled")
    void cancel_alreadyCancelled() {
        sip.setStatus("cancelled");
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        assertThatThrownBy(() -> sipService.cancel(sipId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test @DisplayName("delete — soft deletes SIP")
    void delete_success() {
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        doNothing().when(sipRepo).softDelete(any(), any());
        sipService.delete(sipId);
        verify(sipRepo).softDelete(eq(sipId), any(LocalDateTime.class));
    }

    // ── UNIFIED STATUS ────────────────────────────────────────────────────────
    @Test @DisplayName("updateSipStatus — delegates to pause")
    void updateStatus_pause() {
        UpdateSipStatusDTO dto = new UpdateSipStatusDTO();
        dto.setStatus("paused");
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(sipRepo.updateStatus(any(), any(), anyInt())).thenReturn(1);
        assertThatCode(() -> sipService.updateSipStatus(sipId, dto))
                .doesNotThrowAnyException();
    }

    @Test @DisplayName("updateSipStatus — throws for invalid status")
    void updateStatus_invalid() {
        UpdateSipStatusDTO dto = new UpdateSipStatusDTO();
        dto.setStatus("banana");
        assertThatThrownBy(() -> sipService.updateSipStatus(sipId, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Invalid status");
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private CreateSipDTO buildDTO() {
        CreateSipDTO dto = new CreateSipDTO();
        dto.setAccountId(accountId);
        dto.setFundId(UUID.randomUUID());
        dto.setSipType("regular");
        dto.setMonthlyAmount(new BigDecimal("5000"));
        dto.setSipDay(5);
        dto.setStartDate(LocalDate.now());
        return dto;
    }
}
