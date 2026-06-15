package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Fund;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.PortfolioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.logging.Logger;

/**
 * Portfolio calculations using DB-based NAV.
 *
 * NAV is updated nightly at 11 PM by SipScheduler.
 * No AMFI calls made here — reads fund.currentNav from DB only.
 * This makes portfolio APIs fast and consistent.
 */
@Service
public class PortfolioServiceImpl implements PortfolioService {

    private static final Logger log =
            Logger.getLogger(PortfolioServiceImpl.class.getName());

    @Autowired private SipRepository       sipRepo;
    @Autowired private SipNavLogRepository navLogRepo;
    @Autowired private FundRepository      fundRepo;
    @Autowired private AccountRepository   accountRepo;

    // Note: AmfiNavService NOT injected — portfolio reads from DB only

    // ── SUMMARY ───────────────────────────────────────────────────────────────
    @Override
    public PortfolioSummaryDTO getSummary(UUID accountId) {
        accountRepo.findById(accountId)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account", accountId));

        BigDecimal totalInvested = orZero(
                sipRepo.sumTotalInvestedByAccount(accountId));
        BigDecimal totalUnits    = orZero(
                sipRepo.sumTotalUnitsByAccount(accountId));

        long activeSips    = sipRepo.countByAccountAndStatus(accountId, "active");
        long pausedSips    = sipRepo.countByAccountAndStatus(accountId, "paused");
        long completedSips = sipRepo.countByAccountAndStatus(accountId, "completed");
        long cancelledSips = sipRepo.countByAccountAndStatus(accountId, "cancelled");
        long totalSips     = activeSips + pausedSips + completedSips + cancelledSips;

        // Read current value from DB NAV — updated nightly by scheduler
        BigDecimal currentValue   = calculateCurrentValue(accountId);
        BigDecimal absoluteReturn = currentValue.subtract(totalInvested);
        BigDecimal returnPct      = calcReturnPct(absoluteReturn, totalInvested);

        PortfolioSummaryDTO dto = new PortfolioSummaryDTO();
        dto.setAccountId(accountId);
        dto.setTotalInvested(scale2(totalInvested));
        dto.setCurrentValue(scale2(currentValue));
        dto.setAbsoluteReturn(scale2(absoluteReturn));
        dto.setReturnPct(returnPct);
        dto.setTotalUnits(totalUnits.setScale(4, RoundingMode.HALF_UP));
        dto.setSipCounts(new SipCountDTO(
                totalSips, activeSips, pausedSips, completedSips, cancelledSips));
        return dto;
    }

    // ── ALLOCATION ────────────────────────────────────────────────────────────
    @Override
    public PortfolioAllocationDTO getAllocation(UUID accountId) {
        accountRepo.findById(accountId)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account", accountId));

        List<Object[]> rows = sipRepo.sumInvestedByFundType(accountId);

        BigDecimal grandTotal = BigDecimal.ZERO;
        Map<String, BigDecimal> amountByType = new LinkedHashMap<>();

        for (Object[] row : rows) {
            String     fundType = row[0] != null ? row[0].toString() : "unknown";
            BigDecimal amount   = row[1] != null
                    ? new BigDecimal(row[1].toString()) : BigDecimal.ZERO;
            amountByType.put(fundType, amount);
            grandTotal = grandTotal.add(amount);
        }

        List<AllocationItemDTO> breakdown = new ArrayList<>();
        final BigDecimal total = grandTotal;

        for (Map.Entry<String, BigDecimal> entry : amountByType.entrySet()) {
            BigDecimal pct = BigDecimal.ZERO;
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                pct = entry.getValue()
                        .divide(total, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"))
                        .setScale(2, RoundingMode.HALF_UP);
            }
            breakdown.add(new AllocationItemDTO(
                    entry.getKey(), scale2(entry.getValue()), pct));
        }
        breakdown.sort((a, b) ->
                b.getAmountInvested().compareTo(a.getAmountInvested()));

        PortfolioAllocationDTO dto = new PortfolioAllocationDTO();
        dto.setAccountId(accountId);
        dto.setTotalInvested(scale2(grandTotal));
        dto.setBreakdown(breakdown);
        return dto;
    }

    // ── PERFORMANCE ───────────────────────────────────────────────────────────
    @Override
    public PortfolioPerformanceDTO getPerformance(UUID accountId) {
        accountRepo.findById(accountId)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account", accountId));

        BigDecimal totalInvested  = orZero(
                sipRepo.sumTotalInvestedByAccount(accountId));
        BigDecimal currentValue   = calculateCurrentValue(accountId);
        BigDecimal absoluteReturn = currentValue.subtract(totalInvested);
        BigDecimal returnPct      = calcReturnPct(absoluteReturn, totalInvested);

        List<Sip> sips = sipRepo
                .findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId);
        List<SipPerformanceDTO> sipBreakdown = new ArrayList<>();

        for (Sip sip : sips) {
            BigDecimal sipInvested = orZero(
                    navLogRepo.sumTotalAmountBySipId(sip.getId()));
            BigDecimal sipUnits    = orZero(
                    navLogRepo.sumTotalUnitsBySipId(sip.getId()));

            BigDecimal sipCurrentValue = BigDecimal.ZERO;
            String     fundName        = "Unknown";

            if (sip.getFundId() != null) {
                Fund fund = fundRepo.findById(sip.getFundId()).orElse(null);
                if (fund != null) {
                    fundName = fund.getAmfiSchemeName();
                    // Read NAV from DB — updated by nightly scheduler
                    if (fund.getCurrentNav() != null) {
                        sipCurrentValue = sipUnits
                                .multiply(fund.getCurrentNav())
                                .setScale(2, RoundingMode.HALF_UP);
                    }
                }
            } else if (sip.getFundNameOverride() != null) {
                fundName = sip.getFundNameOverride();
            }

            BigDecimal sipReturn    = sipCurrentValue.subtract(sipInvested);
            BigDecimal sipReturnPct = calcReturnPct(sipReturn, sipInvested);

            SipPerformanceDTO sipDto = new SipPerformanceDTO();
            sipDto.setSipId(sip.getId());
            sipDto.setFundName(fundName);
            sipDto.setStatus(sip.getStatus());
            sipDto.setTotalInvested(scale2(sipInvested));
            sipDto.setCurrentValue(sipCurrentValue);
            sipDto.setAbsoluteReturn(scale2(sipReturn));
            sipDto.setReturnPct(sipReturnPct);
            sipDto.setTotalUnits(sipUnits.setScale(4, RoundingMode.HALF_UP));
            sipBreakdown.add(sipDto);
        }

        PortfolioPerformanceDTO dto = new PortfolioPerformanceDTO();
        dto.setAccountId(accountId);
        dto.setTotalInvested(scale2(totalInvested));
        dto.setCurrentValue(scale2(currentValue));
        dto.setAbsoluteReturn(scale2(absoluteReturn));
        dto.setReturnPct(returnPct);
        dto.setSips(sipBreakdown);
        return dto;
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private BigDecimal calculateCurrentValue(UUID accountId) {
        List<Sip> sips = sipRepo
                .findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId);
        BigDecimal total = BigDecimal.ZERO;

        for (Sip sip : sips) {
            BigDecimal units = orZero(
                    navLogRepo.sumTotalUnitsBySipId(sip.getId()));
            if (units.compareTo(BigDecimal.ZERO) == 0) continue;

            if (sip.getFundId() != null) {
                BigDecimal cv = fundRepo.findById(sip.getFundId())
                        .map(f -> f.getCurrentNav() != null
                                ? units.multiply(f.getCurrentNav())
                                : BigDecimal.ZERO)
                        .orElse(BigDecimal.ZERO);
                total = total.add(cv);
            }
        }
        return total;
    }

    private BigDecimal calcReturnPct(BigDecimal absolute, BigDecimal invested) {
        if (invested.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return absolute
                .divide(invested, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal orZero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private BigDecimal scale2(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
