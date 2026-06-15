package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.InstalmentReceiptDTO;
import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.service.impl.SipNavLogServiceImpl;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("SipNavLogService — Instalment Recording")
class SipNavLogServiceTest {

    @Mock SipNavLogRepository navLogRepo;
    @Mock SipRepository sipRepo;
    @Mock FundRepository fundRepo;
    @Mock SipGoalRepository goalRepo;
    @Mock NotificationHelper notifHelper;
    @Mock NotificationService notificationService;
    @Mock NotificationTypeRepository notifTypeRepo;
    @InjectMocks SipNavLogServiceImpl navLogService;

    private UUID sipId, fundId, accountId;
    private Sip sip;
    private Fund fund;

    @BeforeEach
    void setUp() {
        sipId     = UUID.randomUUID();
        fundId    = UUID.randomUUID();
        accountId = UUID.randomUUID();

        sip = new Sip();
        sip.setId(sipId);
        sip.setAccountId(accountId);
        sip.setFundId(fundId);
        sip.setMonthlyAmount(new BigDecimal("5000"));
        sip.setStatus("active");

        fund = new Fund();
        fund.setId(fundId);
        fund.setAmfiSchemeName("HDFC Test Fund");
        fund.setCurrentNav(new BigDecimal("100.00"));
        fund.setCurrentNavDate(LocalDate.now());
        fund.setActive(true);

        // Default: no goals
        when(goalRepo.findBySipIdOrderBySortOrderAsc(sipId)).thenReturn(List.of());
    }

    // ── RECORD INSTALMENT — HAPPY PATH ────────────────────────────────────────
    @Test @DisplayName("recordInstalment — success with catalogue fund NAV")
    void recordInstalment_success() {
        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navLogRepo.getNextInstalmentNo(sipId)).thenReturn(1);
        when(navLogRepo.save(any())).thenAnswer(inv -> {
            SipNavLog l = inv.getArgument(0);
            l.setId(1L);
            return l;
        });

        InstalmentReceiptDTO receipt = navLogService.recordInstalment(sipId, dto);

        assertThat(receipt.getSipId()).isEqualTo(sipId);
        assertThat(receipt.getFundName()).isEqualTo("HDFC Test Fund");
        assertThat(receipt.getNavValue()).isEqualTo(new BigDecimal("100.00"));
        assertThat(receipt.getAmount()).isEqualByComparingTo("5000.00");
        // units = 5000 / 100 = 50
        assertThat(receipt.getTotalUnitsPurchased()).isEqualByComparingTo("50.000000");
        assertThat(receipt.getStatus()).isEqualTo("recorded");
        assertThat(receipt.getGoalSplits()).isEmpty();
        verify(notifHelper).push(eq("SIP_INSTALMENT_RECORDED"), eq(accountId),
                anyString(), anyString(), eq("SIP"), eq(sipId));
    }

    @Test @DisplayName("recordInstalment — custom amount overrides SIP monthly amount")
    void recordInstalment_customAmount() {
        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());
        dto.setAmount(new BigDecimal("10000"));

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navLogRepo.getNextInstalmentNo(sipId)).thenReturn(2);
        when(navLogRepo.save(any())).thenAnswer(inv -> {
            SipNavLog l = inv.getArgument(0);
            l.setId(2L);
            return l;
        });

        InstalmentReceiptDTO receipt = navLogService.recordInstalment(sipId, dto);

        assertThat(receipt.getAmount()).isEqualByComparingTo("10000.00");
        // units = 10000 / 100 = 100
        assertThat(receipt.getTotalUnitsPurchased()).isEqualByComparingTo("100.000000");
    }

    // ── SIP NOT FOUND ─────────────────────────────────────────────────────────
    @Test @DisplayName("recordInstalment — throws ResourceNotFoundException when SIP missing")
    void recordInstalment_sipNotFound() {
        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> navLogService.recordInstalment(sipId, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── SIP NOT ACTIVE ────────────────────────────────────────────────────────
    @Test @DisplayName("recordInstalment — throws BusinessRuleException when SIP not active")
    void recordInstalment_sipNotActive() {
        sip.setStatus("paused");
        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));

        assertThatThrownBy(() -> navLogService.recordInstalment(sipId, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("paused");
    }

    // ── DUPLICATE MONTH ───────────────────────────────────────────────────────
    @Test @DisplayName("recordInstalment — throws DuplicateResourceException for duplicate month")
    void recordInstalment_duplicateMonth() {
        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(true);

        assertThatThrownBy(() -> navLogService.recordInstalment(sipId, dto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("instalment already exists");
    }

    // ── MISSING NAV (CATALOGUE FUND) ──────────────────────────────────────────
    @Test @DisplayName("recordInstalment — throws BusinessRuleException when fund has no NAV")
    void recordInstalment_missingNav() {
        fund.setCurrentNav(null);

        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));

        assertThatThrownBy(() -> navLogService.recordInstalment(sipId, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("No NAV available");
    }

    // ── EXTERNAL FUND — MANUAL NAV REQUIRED ───────────────────────────────────
    @Test @DisplayName("recordInstalment — external fund requires navValue")
    void recordInstalment_externalFundRequiresNav() {
        sip.setFundId(null);
        sip.setFundNameOverride("External Fund XYZ");

        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());
        // navValue not provided

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);

        assertThatThrownBy(() -> navLogService.recordInstalment(sipId, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("external fund");
    }

    @Test @DisplayName("recordInstalment — external fund succeeds with manual navValue")
    void recordInstalment_externalFundWithManualNav() {
        sip.setFundId(null);
        sip.setFundNameOverride("External Fund XYZ");

        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());
        dto.setNavValue(new BigDecimal("50"));

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);
        when(navLogRepo.getNextInstalmentNo(sipId)).thenReturn(1);
        when(navLogRepo.save(any())).thenAnswer(inv -> {
            SipNavLog l = inv.getArgument(0);
            l.setId(3L);
            return l;
        });

        InstalmentReceiptDTO receipt = navLogService.recordInstalment(sipId, dto);

        assertThat(receipt.getFundName()).isEqualTo("External Fund XYZ");
        assertThat(receipt.getNavValue()).isEqualByComparingTo("50");
        // units = 5000 / 50 = 100
        assertThat(receipt.getTotalUnitsPurchased()).isEqualByComparingTo("100.000000");
    }

    // ── GOAL SPLITS ───────────────────────────────────────────────────────────
    @Test @DisplayName("recordInstalment — splits units/amount across goals")
    void recordInstalment_withGoalSplits() {
        SipGoal goal1 = new SipGoal();
        goal1.setId(UUID.randomUUID());
        goal1.setSipId(sipId);
        goal1.setGoalName("House");
        goal1.setAllocationPct(new BigDecimal("60"));

        SipGoal goal2 = new SipGoal();
        goal2.setId(UUID.randomUUID());
        goal2.setSipId(sipId);
        goal2.setGoalName("Car");
        goal2.setAllocationPct(new BigDecimal("40"));

        when(goalRepo.findBySipIdOrderBySortOrderAsc(sipId))
                .thenReturn(List.of(goal1, goal2));

        RecordInstalmentDTO dto = new RecordInstalmentDTO();
        dto.setInstalmentDate(LocalDate.now());

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(navLogRepo.existsForMonth(eq(sipId), anyInt(), anyInt())).thenReturn(false);
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navLogRepo.getNextInstalmentNo(sipId)).thenReturn(1);
        when(navLogRepo.save(any())).thenAnswer(inv -> {
            SipNavLog l = inv.getArgument(0);
            l.setId(4L);
            return l;
        });

        InstalmentReceiptDTO receipt = navLogService.recordInstalment(sipId, dto);

        assertThat(receipt.getGoalSplits()).hasSize(2);
        // amount 5000 split 60/40 -> 3000.00 / 2000.00
        assertThat(receipt.getGoalSplits().get(0).getAmountAllocated()).isEqualByComparingTo("3000.00");
        assertThat(receipt.getGoalSplits().get(1).getAmountAllocated()).isEqualByComparingTo("2000.00");
        // units 50 split 60/40 -> 30 / 20
        assertThat(receipt.getGoalSplits().get(0).getUnitsAllocated()).isEqualByComparingTo("30.000000");
        assertThat(receipt.getGoalSplits().get(1).getUnitsAllocated()).isEqualByComparingTo("20.000000");
    }

    // ── GET RECEIPTS BY SIP ───────────────────────────────────────────────────
    @Test @DisplayName("getReceiptsBySip — returns empty list when no instalments")
    void getReceiptsBySip_empty() {
        when(navLogRepo.findBySipIdOrderByInstalmentNoAsc(sipId)).thenReturn(List.of());
        assertThat(navLogService.getReceiptsBySip(sipId)).isEmpty();
    }

    @Test @DisplayName("getReceiptsBySip — returns receipts with resolved fund name and NAV date")
    void getReceiptsBySip_returnsReceipts() {
        SipNavLog log = new SipNavLog();
        log.setId(5L);
        log.setSipId(sipId);
        log.setInstalmentNo(1);
        log.setInstalmentDate(LocalDate.now());
        log.setNavValue(new BigDecimal("100"));
        log.setAmount(new BigDecimal("5000"));
        log.setTotalUnitsPurchased(new BigDecimal("50"));
        log.setStatus("recorded");

        when(navLogRepo.findBySipIdOrderByInstalmentNoAsc(sipId)).thenReturn(List.of(log));
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));

        List<InstalmentReceiptDTO> receipts = navLogService.getReceiptsBySip(sipId);

        assertThat(receipts).hasSize(1);
        assertThat(receipts.get(0).getFundName()).isEqualTo("HDFC Test Fund");
        assertThat(receipts.get(0).getNavDate()).isEqualTo(fund.getCurrentNavDate());
    }

    // ── GET SINGLE RECEIPT ────────────────────────────────────────────────────
    @Test @DisplayName("getReceipt — returns receipt when found")
    void getReceipt_found() {
        SipNavLog log = new SipNavLog();
        log.setId(6L);
        log.setSipId(sipId);
        log.setInstalmentNo(1);
        log.setInstalmentDate(LocalDate.now());
        log.setNavValue(new BigDecimal("100"));
        log.setAmount(new BigDecimal("5000"));
        log.setTotalUnitsPurchased(new BigDecimal("50"));
        log.setStatus("recorded");

        when(navLogRepo.findById(6L)).thenReturn(Optional.of(log));
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));

        InstalmentReceiptDTO receipt = navLogService.getReceipt(6L);
        assertThat(receipt.getId()).isEqualTo(6L);
    }

    @Test @DisplayName("getReceipt — throws ResourceNotFoundException when missing")
    void getReceipt_notFound() {
        when(navLogRepo.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> navLogService.getReceipt(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET BY SIP (raw entities) ─────────────────────────────────────────────
    @Test @DisplayName("getBySip — returns raw nav log entities")
    void getBySip_returnsList() {
        SipNavLog log = new SipNavLog();
        log.setSipId(sipId);
        when(navLogRepo.findBySipIdOrderByInstalmentNoAsc(sipId)).thenReturn(List.of(log));
        assertThat(navLogService.getBySip(sipId)).hasSize(1);
    }

    // ── SUM TOTALS ────────────────────────────────────────────────────────────
    @Test @DisplayName("sumTotalUnits — returns sum when present")
    void sumTotalUnits_present() {
        when(navLogRepo.sumTotalUnitsBySipId(sipId)).thenReturn(new BigDecimal("150.5"));
        assertThat(navLogService.sumTotalUnits(sipId)).isEqualByComparingTo("150.5");
    }

    @Test @DisplayName("sumTotalUnits — returns zero when null")
    void sumTotalUnits_null() {
        when(navLogRepo.sumTotalUnitsBySipId(sipId)).thenReturn(null);
        assertThat(navLogService.sumTotalUnits(sipId)).isEqualByComparingTo("0");
    }

    @Test @DisplayName("sumTotalAmount — returns sum when present")
    void sumTotalAmount_present() {
        when(navLogRepo.sumTotalAmountBySipId(sipId)).thenReturn(new BigDecimal("15000"));
        assertThat(navLogService.sumTotalAmount(sipId)).isEqualByComparingTo("15000");
    }

    @Test @DisplayName("sumTotalAmount — returns zero when null")
    void sumTotalAmount_null() {
        when(navLogRepo.sumTotalAmountBySipId(sipId)).thenReturn(null);
        assertThat(navLogService.sumTotalAmount(sipId)).isEqualByComparingTo("0");
    }
}
