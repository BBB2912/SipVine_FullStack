package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.InstalmentReceiptDTO;
import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.SipNavLogService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;

@Service
public class SipNavLogServiceImpl implements SipNavLogService {

    private static final Logger log =
            Logger.getLogger(SipNavLogServiceImpl.class.getName());
    @Autowired private NotificationHelper notifHelper;
    @Autowired private NotificationService      notificationService;
    @Autowired private NotificationTypeRepository notifTypeRepo;


    @Autowired private SipNavLogRepository navLogRepo;
    @Autowired private SipRepository       sipRepo;
    @Autowired private FundRepository      fundRepo;
    @Autowired private SipGoalRepository   goalRepo;

    // Note: AmfiNavService NOT injected here.
    // NAV is read from funds table — updated nightly at 11 PM by scheduler.
    // No AMFI API call during instalment recording.

    @Override
    @Transactional
    public InstalmentReceiptDTO recordInstalment(UUID sipId,
                                                  RecordInstalmentDTO dto) {
        // Step 1 — Validate SIP
        Sip sip = sipRepo.findByIdAndDeletedAtIsNull(sipId)
                .orElseThrow(() -> new ResourceNotFoundException("SIP", sipId));

        if (!"active".equals(sip.getStatus()))
            throw new BusinessRuleException(
                    "Cannot record instalment — SIP is " + sip.getStatus());

        // Step 2 — Duplicate month check
        LocalDate instalmentDate = dto.getInstalmentDate() != null
                ? dto.getInstalmentDate() : LocalDate.now();

        if (navLogRepo.existsForMonth(sipId,
                instalmentDate.getYear(),
                instalmentDate.getMonthValue()))
            throw new DuplicateResourceException(
                    "An instalment already exists for " +
                    instalmentDate.getMonth() + " " +
                    instalmentDate.getYear());

        // Step 3 — Resolve NAV
        // Read directly from funds table — set by 11 PM nightly scheduler
        // No AMFI API call needed here
        BigDecimal navValue;
        LocalDate  navDate;
        String     fundName;

        if (sip.getFundId() != null) {
            Fund fund = fundRepo.findById(sip.getFundId()).orElse(null);
            if (fund != null) {
                fundName = fund.getAmfiSchemeName();

                // Use NAV from DB — scheduler kept it fresh last night
                if (fund.getCurrentNav() == null)
                    throw new BusinessRuleException(
                            "No NAV available for " + fund.getAmfiSchemeName() +
                            ". Please wait for nightly NAV update " +
                            "or use POST /api/funds/trigger-nav-update.");

                navValue = fund.getCurrentNav();
                // Use AMFI's date from DB — not today's date
                navDate  = fund.getCurrentNavDate() != null
                        ? fund.getCurrentNavDate() : instalmentDate;

                log.info("Using DB NAV for instalment: " +
                         fund.getAmfiSchemeName() +
                         " → " + navValue +
                         " (NAV date: " + navDate + ")");
            } else {
                // Fund ID set but fund deleted — treat as external
                fundName = sip.getFundNameOverride() != null
                        ? sip.getFundNameOverride() : "External Fund";
                navValue = requireManualNav(dto);
                navDate  = instalmentDate;
            }
        } else {
            // No fund ID — external fund, manual NAV required
            fundName = sip.getFundNameOverride() != null
                    ? sip.getFundNameOverride() : "External Fund";
            navValue = requireManualNav(dto);
            navDate  = instalmentDate;
        }

        // Step 4 — Resolve amount
        BigDecimal amount = (dto.getAmount() != null
                && dto.getAmount().compareTo(BigDecimal.ZERO) > 0)
                ? dto.getAmount() : sip.getMonthlyAmount();

        // Step 5 — Calculate units and save
        // units = amount / NAV
        BigDecimal units = amount.divide(navValue, 6, RoundingMode.HALF_UP);

        SipNavLog navLog = new SipNavLog();
        navLog.setSipId(sipId);
        navLog.setInstalmentNo(navLogRepo.getNextInstalmentNo(sipId));
        navLog.setInstalmentDate(instalmentDate);
        navLog.setNavValue(navValue);
        navLog.setAmount(amount);
        navLog.setTotalUnitsPurchased(units);
        navLog.setStatus(dto.getStatus() != null
                ? dto.getStatus() : "recorded");
        navLog.setNote(dto.getNote());
        SipNavLog saved = navLogRepo.save(navLog);
        // Notify investor about instalment recorded
        try {
            notifHelper.push("SIP_INSTALMENT_RECORDED",
                  sip.getAccountId(),
                  "SIP Instalment Recorded",
                  "Instalment #" + saved.getInstalmentNo() + " recorded. "
                  + saved.getTotalUnitsPurchased() + " units purchased.",
                  "SIP", sipId);
        } catch (Exception ignored) {}

        log.info("Instalment recorded — SIP: " + sipId +
                 " | Amount: " + amount +
                 " | NAV: " + navValue +
                 " | Units: " + units);

        // Step 6 — Build dynamic receipt with current goals
        List<SipGoal> goals =
                goalRepo.findBySipIdOrderBySortOrderAsc(sipId);
        InstalmentReceiptDTO receipt = buildReceipt(saved, fundName, navDate, goals);
        notify(sip.getAccountId(), "SIP_INSTALMENT_RECORDED",
               "SIP instalment recorded",
               "Instalment #" + saved.getInstalmentNo() +
               " of \u20B9" + amount + " recorded for " + fundName,
               "sips/" + sipId, sipId);
        return receipt;
    }

    // ── GET ALL RECEIPTS ──────────────────────────────────────────────────────
    @Override
    public List<InstalmentReceiptDTO> getReceiptsBySip(UUID sipId) {
        List<SipNavLog> logs =
                navLogRepo.findBySipIdOrderByInstalmentNoAsc(sipId);
        if (logs.isEmpty()) return new ArrayList<>();

        String    fundName = resolveFundName(sipId);
        LocalDate navDate  = resolveNavDate(sipId);
        List<SipGoal> goals =
                goalRepo.findBySipIdOrderBySortOrderAsc(sipId);

        return logs.stream()
                .map(l -> buildReceipt(l, fundName, navDate, goals))
                .collect(Collectors.toList());
    }

    // ── GET SINGLE RECEIPT ────────────────────────────────────────────────────
    @Override
    public InstalmentReceiptDTO getReceipt(long instalmentId) {
        SipNavLog navLog = navLogRepo.findById(instalmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Instalment", instalmentId));

        String    fundName = resolveFundName(navLog.getSipId());
        LocalDate navDate  = resolveNavDate(navLog.getSipId());
        List<SipGoal> goals =
                goalRepo.findBySipIdOrderBySortOrderAsc(navLog.getSipId());

        return buildReceipt(navLog, fundName, navDate, goals);
    }

    @Override
    public List<SipNavLog> getBySip(UUID sipId) {
        return navLogRepo.findBySipIdOrderByInstalmentNoAsc(sipId);
    }

    @Override
    public BigDecimal sumTotalUnits(UUID sipId) {
        BigDecimal v = navLogRepo.sumTotalUnitsBySipId(sipId);
        return v != null ? v : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal sumTotalAmount(UUID sipId) {
        BigDecimal v = navLogRepo.sumTotalAmountBySipId(sipId);
        return v != null ? v : BigDecimal.ZERO;
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private InstalmentReceiptDTO buildReceipt(SipNavLog navLog,
                                               String fundName,
                                               LocalDate navDate,
                                               List<SipGoal> goals) {
        InstalmentReceiptDTO r = new InstalmentReceiptDTO();
        r.setId(navLog.getId());
        r.setSipId(navLog.getSipId());
        r.setFundName(fundName);
        r.setInstalmentNo(navLog.getInstalmentNo());
        r.setInstalmentDate(navLog.getInstalmentDate());
        r.setNavValue(navLog.getNavValue());
        r.setNavDate(navDate);
        r.setAmount(navLog.getAmount().setScale(2, RoundingMode.HALF_UP));
        r.setTotalUnitsPurchased(
                navLog.getTotalUnitsPurchased()
                        .setScale(6, RoundingMode.HALF_UP));
        r.setStatus(navLog.getStatus());
        r.setCreatedAt(navLog.getCreatedAt());

        if (goals == null || goals.isEmpty()) {
            r.setGoalSplits(new ArrayList<>());
            r.setNote("No goals assigned. " +
                      "Add via POST /api/sips/{sipId}/goals");
        } else {
            List<InstalmentReceiptDTO.GoalSplitDTO> splits = new ArrayList<>();
            for (SipGoal goal : goals) {
                BigDecimal pct = goal.getAllocationPct();
                splits.add(new InstalmentReceiptDTO.GoalSplitDTO(
                        goal.getId(),
                        goal.getGoalName(),
                        pct,
                        navLog.getTotalUnitsPurchased()
                                .multiply(pct)
                                .divide(new BigDecimal("100"), 6,
                                        RoundingMode.HALF_UP),
                        navLog.getAmount()
                                .multiply(pct)
                                .divide(new BigDecimal("100"), 2,
                                        RoundingMode.HALF_UP)
                ));
            }
            r.setGoalSplits(splits);
            r.setNote("Split across " + goals.size() + " goal(s).");
        }
        return r;
    }

    private BigDecimal requireManualNav(RecordInstalmentDTO dto) {
        if (dto.getNavValue() == null ||
                dto.getNavValue().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessRuleException(
                    "This SIP uses an external fund. " +
                    "Please provide navValue in the request body.");
        return dto.getNavValue();
    }

    private String resolveFundName(UUID sipId) {
        Sip sip = sipRepo.findByIdAndDeletedAtIsNull(sipId).orElse(null);
        if (sip == null) return "Unknown Fund";
        if (sip.getFundId() != null)
            return fundRepo.findById(sip.getFundId())
                    .map(Fund::getAmfiSchemeName)
                    .orElse(sip.getFundNameOverride() != null
                            ? sip.getFundNameOverride() : "Unknown Fund");
        return sip.getFundNameOverride() != null
                ? sip.getFundNameOverride() : "External Fund";
    }

    private LocalDate resolveNavDate(UUID sipId) {
        Sip sip = sipRepo.findByIdAndDeletedAtIsNull(sipId).orElse(null);
        if (sip != null && sip.getFundId() != null)
            return fundRepo.findById(sip.getFundId())
                    .map(Fund::getCurrentNavDate)
                    .orElse(LocalDate.now());
        return LocalDate.now();
    }

    // ── NOTIFICATION HELPER ───────────────────────────────────────────────────
    private void notify(UUID accountId, String typeCode,
                        String title, String body,
                        String linkKey, UUID entityId) {
        try {
            notifTypeRepo.findByCode(typeCode).ifPresent(type -> {
                CreateNotificationDTO nd = new CreateNotificationDTO();
                nd.setAccountId(accountId);
                nd.setTypeId(type.getId());
                nd.setTitle(title);
                nd.setBody(body);
                nd.setLinkKey(linkKey);
                nd.setEntityId(entityId);
                notificationService.create(nd);
            });
        } catch (Exception ex) {}
    }

}
