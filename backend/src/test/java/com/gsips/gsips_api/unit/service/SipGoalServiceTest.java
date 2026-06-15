package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.SipGoalServiceImpl;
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
@DisplayName("SipGoalService — Goal Management and Progress")
class SipGoalServiceTest {

    @Mock SipGoalRepository        goalRepo;
    @Mock SipRepository            sipRepo;
    @Mock SipNavLogRepository      navLogRepo;
    @Mock FundRepository           fundRepo;
    @Mock FundNavHistoryRepository navHistoryRepo;
    @InjectMocks SipGoalServiceImpl goalService;

    private UUID    goalId, sipId, fundId, accountId;
    private SipGoal goal;
    private Sip     sip;
    private Fund    fund;

    @BeforeEach
    void setUp() {
        goalId    = UUID.randomUUID();
        sipId     = UUID.randomUUID();
        fundId    = UUID.randomUUID();
        accountId = UUID.randomUUID();

        fund = new Fund();
        fund.setId(fundId);
        fund.setAmfiSchemeName("HDFC Large Cap");
        fund.setCurrentNav(new BigDecimal("100.20"));
        fund.setCurrentNavDate(LocalDate.now());

        sip = new Sip();
        sip.setId(sipId);
        sip.setAccountId(accountId);
        sip.setFundId(fundId);
        sip.setMonthlyAmount(new BigDecimal("50000"));
        sip.setStartDate(LocalDate.now().minusMonths(2));
        sip.setStatus("active");

        goal = new SipGoal();
        goal.setId(goalId);
        goal.setSipId(sipId);
        goal.setGoalName("Rent");
        goal.setAllocationPct(new BigDecimal("25"));
        goal.setTargetAmount(new BigDecimal("10000"));
        goal.setTargetDate(LocalDate.now().plusYears(2));
        goal.setSortOrder(1);
    }

    // ── ADD GOAL ──────────────────────────────────────────────────────────────

    @Test @DisplayName("addGoal — creates goal with 25% allocation")
    void addGoal_success() {
        CreateSipGoalDTO dto = new CreateSipGoalDTO();
        dto.setGoalName("Rent");
        dto.setAllocationPct(new BigDecimal("25"));
        dto.setTargetAmount(new BigDecimal("10000"));
        dto.setTargetDate(LocalDate.now().plusYears(2));
        dto.setSortOrder(1);

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(goalRepo.sumAllocationPctBySipId(sipId)).thenReturn(BigDecimal.ZERO);
        when(goalRepo.save(any())).thenReturn(goal);

        SipGoal result = goalService.addGoal(sipId, dto);
        assertThat(result.getGoalName()).isEqualTo("Rent");
        assertThat(result.getAllocationPct()).isEqualByComparingTo("25");
    }

    @Test @DisplayName("addGoal — exceeds 100% throws BusinessRuleException")
    void addGoal_exceeds100Pct() {
        CreateSipGoalDTO dto = new CreateSipGoalDTO();
        dto.setGoalName("House");
        dto.setAllocationPct(new BigDecimal("60"));
        dto.setSortOrder(2);

        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(goalRepo.sumAllocationPctBySipId(sipId)).thenReturn(new BigDecimal("70"));

        assertThatThrownBy(() -> goalService.addGoal(sipId, dto))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("100");
    }

    @Test @DisplayName("addGoal — SIP not found throws ResourceNotFoundException")
    void addGoal_sipNotFound() {
        when(sipRepo.findByIdAndDeletedAtIsNull(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> goalService.addGoal(UUID.randomUUID(), new CreateSipGoalDTO()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET PROGRESS ──────────────────────────────────────────────────────────

    @Test @DisplayName("getProgress — returns profit-based progressPct")
    void getProgress_profitBased() {
        when(goalRepo.findById(goalId)).thenReturn(Optional.of(goal));
        when(goalRepo.sumInvestedAmountByGoal(goalId)).thenReturn(new BigDecimal("12500"));
        when(goalRepo.sumUnitsByGoal(goalId)).thenReturn(new BigDecimal("125"));
        when(goalRepo.countInstalmentsByGoal(goalId)).thenReturn(1L);
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navHistoryRepo.findPreviousNavValues(any(), any())).thenReturn(List.of());
        when(navHistoryRepo.findMonthStartNavValues(any(), any(), any())).thenReturn(List.of());

        GoalProgressDTO dto = goalService.getProgress(goalId);

        // currentValue = 125 × 100.20 = 12525
        // profit = 12525 - 12500 = 25
        // progressPct = 25 / 10000 × 100 = 0.25%
        assertThat(dto.getCurrentValue()).isEqualByComparingTo("12525.00");
        assertThat(dto.getOverallGainLoss()).isEqualByComparingTo("25.00");
        assertThat(dto.getProgressPct()).isEqualByComparingTo("0.25");
        assertThat(dto.getRemainingAmount()).isEqualByComparingTo("9975.00");
        assertThat(dto.isGoalAchieved()).isFalse();
    }

    @Test @DisplayName("getProgress — goal achieved when profit >= target")
    void getProgress_goalAchieved() {
        // Set NAV such that profit = 10000 (= target)
        fund.setCurrentNav(new BigDecimal("180")); // 125 × 180 = 22500; profit = 22500-12500 = 10000

        when(goalRepo.findById(goalId)).thenReturn(Optional.of(goal));
        when(goalRepo.sumInvestedAmountByGoal(goalId)).thenReturn(new BigDecimal("12500"));
        when(goalRepo.sumUnitsByGoal(goalId)).thenReturn(new BigDecimal("125"));
        when(goalRepo.countInstalmentsByGoal(goalId)).thenReturn(1L);
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navHistoryRepo.findPreviousNavValues(any(), any())).thenReturn(List.of());
        when(navHistoryRepo.findMonthStartNavValues(any(), any(), any())).thenReturn(List.of());

        GoalProgressDTO dto = goalService.getProgress(goalId);

        assertThat(dto.isGoalAchieved()).isTrue();
        assertThat(dto.getProgressPct()).isEqualByComparingTo("100.00");
        assertThat(dto.getRemainingAmount()).isEqualByComparingTo("0.00");
    }

    @Test @DisplayName("getProgress — negative when in loss")
    void getProgress_inLoss() {
        fund.setCurrentNav(new BigDecimal("95")); // 125 × 95 = 11875; profit = 11875-12500 = -625

        when(goalRepo.findById(goalId)).thenReturn(Optional.of(goal));
        when(goalRepo.sumInvestedAmountByGoal(goalId)).thenReturn(new BigDecimal("12500"));
        when(goalRepo.sumUnitsByGoal(goalId)).thenReturn(new BigDecimal("125"));
        when(goalRepo.countInstalmentsByGoal(goalId)).thenReturn(1L);
        when(sipRepo.findByIdAndDeletedAtIsNull(sipId)).thenReturn(Optional.of(sip));
        when(fundRepo.findById(fundId)).thenReturn(Optional.of(fund));
        when(navHistoryRepo.findPreviousNavValues(any(), any())).thenReturn(List.of());
        when(navHistoryRepo.findMonthStartNavValues(any(), any(), any())).thenReturn(List.of());

        GoalProgressDTO dto = goalService.getProgress(goalId);

        assertThat(dto.getOverallGainLoss()).isNegative();
        assertThat(dto.getProgressPct()).isNegative();
        assertThat(dto.isGoalAchieved()).isFalse();
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("deleteGoal — removes goal")
    void deleteGoal() {
        when(goalRepo.findById(goalId)).thenReturn(Optional.of(goal));
        goalService.deleteGoal(goalId);
        verify(goalRepo).deleteById(goalId);
    }
}
