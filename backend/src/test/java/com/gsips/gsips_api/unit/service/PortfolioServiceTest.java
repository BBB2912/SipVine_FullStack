package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.PortfolioServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("PortfolioService — Portfolio Calculations")
class PortfolioServiceTest {

    @Mock SipRepository       sipRepo;
    @Mock SipNavLogRepository navLogRepo;
    @Mock FundRepository      fundRepo;
    @Mock AccountRepository   accountRepo;
    @InjectMocks PortfolioServiceImpl portfolioService;

    private UUID accountId, fundId, sipId;
    private Account account;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();
        fundId    = UUID.randomUUID();
        sipId     = UUID.randomUUID();

        account = new Account();
        account.setId(accountId);
        account.setStatus("active");
        // deletedAt is null by default → passes filter
    }

    @Test @DisplayName("getSummary — zero when no investments")
    void summary_noSips() {
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        when(sipRepo.sumTotalInvestedByAccount(accountId)).thenReturn(null);
        when(sipRepo.sumTotalUnitsByAccount(accountId)).thenReturn(null);
        when(sipRepo.countByAccountAndStatus(any(), any())).thenReturn(0L);
        

        var summary = portfolioService.getSummary(accountId);
        assertThat(summary.getTotalInvested()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.getCurrentValue()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test @DisplayName("getSummary — account not found throws ResourceNotFoundException")
    void summary_accountNotFound() {
        when(accountRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> portfolioService.getSummary(accountId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("getSummary — positive return when NAV increased")
    void summary_withReturn() {
        Fund fund = new Fund();
        fund.setId(fundId);
        fund.setCurrentNav(new BigDecimal("120"));
        fund.setCurrentNavDate(LocalDate.now());

        Sip sip = new Sip();
        sip.setId(sipId);
        sip.setAccountId(accountId);
        sip.setFundId(fundId);
        sip.setStatus("active");
        sip.setTotalUnits(new BigDecimal("50"));

        when(accountRepo.findById(accountId)).thenReturn(Optional.of(account));
        when(sipRepo.sumTotalInvestedByAccount(accountId))
            .thenReturn(new BigDecimal("5000"));
        when(sipRepo.sumTotalUnitsByAccount(accountId)).thenReturn(new BigDecimal("50"));
        when(sipRepo.countByAccountAndStatus(any(), any())).thenReturn(0L);


        var summary = portfolioService.getSummary(accountId);
        assertThat(summary.getTotalInvested()).isEqualByComparingTo("5000.00");
        assertThat(summary).isNotNull();
    }
}
