package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateSipDTO;
import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.dto.UpdateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipStatusDTO;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.SipRepository;
import com.gsips.gsips_api.service.interfaces.SipNavLogService;
import com.gsips.gsips_api.service.interfaces.SipService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class SipServiceImpl implements SipService {

    private static final Logger log =
            Logger.getLogger(SipServiceImpl.class.getName());
    @Autowired private AuditLogService auditLogService;


    @Autowired private SipRepository    sipRepo;
    @Autowired private AccountRepository accountRepo;

    // @Lazy prevents circular dependency:
    // SipService → SipNavLogService → SipService
    @Lazy
    @Autowired private SipNavLogService navLogService;

    // ── CREATE ────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public Sip create(CreateSipDTO dto) {
        accountRepo.findById(dto.getAccountId())
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account", dto.getAccountId()));

        if (dto.getSipDay() < 1 || dto.getSipDay() > 28)
            throw new BusinessRuleException(
                    "SIP debit date must be between 1 and 28.");
        if (dto.getFundId() == null
                && (dto.getFundNameOverride() == null
                    || dto.getFundNameOverride().isBlank()))
            throw new BusinessRuleException(
                    "Either a fund must be selected or a fund name must be provided.");
        if (dto.getMonthlyAmount() == null
                || dto.getMonthlyAmount().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessRuleException(
                    "Monthly amount must be greater than 0.");
        if ("step_up".equals(dto.getSipType())
                && (dto.getStepUpPct() == null
                    || dto.getStepUpPct().compareTo(BigDecimal.ZERO) <= 0))
            throw new BusinessRuleException(
                    "Step-up percentage is required for a step_up SIP.");

        Sip sip = new Sip();
        sip.setAccountId(dto.getAccountId());
        sip.setFundId(dto.getFundId());
        sip.setFundNameOverride(dto.getFundNameOverride());
        if (dto.getSipName() != null && !dto.getSipName().trim().isEmpty())
            sip.setSipName(dto.getSipName().trim());
        sip.setSipType(dto.getSipType() != null ? dto.getSipType() : "regular");
        sip.setMonthlyAmount(dto.getMonthlyAmount());
        sip.setStepUpPct(dto.getStepUpPct());
        sip.setTotalUnits(dto.getTotalUnits() != null
                ? dto.getTotalUnits() : BigDecimal.ZERO);
        sip.setStartDate(dto.getStartDate() != null
                ? dto.getStartDate() : LocalDate.now());
        sip.setDurationMonths(dto.getDurationMonths());
        sip.setSipDay(dto.getSipDay());
        sip.setStatus("active");

        Sip saved = sipRepo.save(sip);

        // ── Auto-record first instalment if SIP starts today ──────────────────
        triggerFirstInstalmentIfDue(saved);

        return saved;
    }

    /**
     * Records first instalment immediately on SIP creation if:
     *   1. SIP debit day == today's date, OR
     *   2. SIP start date == today (investor wants to start now)
     *
     * This solves the problem where SIP is created at 3 PM
     * but scheduler already ran at 9 AM.
     *
     * SIP creation does NOT fail if instalment fails —
     * scheduler will retry or investor can record manually.
     */
    private void triggerFirstInstalmentIfDue(Sip sip) {
        LocalDate today    = LocalDate.now();
        int       todayDay = today.getDayOfMonth();
        int       sipDay   = sip.getSipDay();

        boolean isDueToday =
                (todayDay == sipDay) ||
                (sip.getStartDate() != null && sip.getStartDate().equals(today));

        if (!isDueToday) {
            log.info("SIP created — first instalment due on day " +
                     sipDay + " of each month. SIP ID: " + sip.getId());
            return;
        }

        log.info("SIP due today — auto-recording first instalment for: "
                + sip.getId());

        try {
            RecordInstalmentDTO dto = new RecordInstalmentDTO();
            dto.setInstalmentDate(today);
            // amount → uses sip.monthlyAmount
            // navValue → fetched from AMFI if fund linked

            navLogService.recordInstalment(sip.getId(), dto);
            log.info("First instalment auto-recorded successfully — SIP: "
                    + sip.getId());

        } catch (Exception e) {
            // Do NOT fail SIP creation if instalment fails
            // Common reasons: AMFI unreachable, fund has no scheme code
            log.warning("First instalment could not be auto-recorded for SIP "
                    + sip.getId() + ": " + e.getMessage() +
                    " — Scheduler will retry or investor can record manually.");
        }
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────
    /**
     * Investor updates their own SIP.
     * Only monthlyAmount, sipDay, durationMonths, stepUpPct can change.
     * Cannot update cancelled or completed SIPs.
     * Uses optimistic locking (rowVersion) to prevent concurrent edits.
     */
    @Override
    @Transactional
    public Sip update(UUID id, UpdateSipDTO dto) {
        Sip sip = getById(id);

        // Cannot edit cancelled or completed SIP
        if ("cancelled".equals(sip.getStatus()) ||
                "completed".equals(sip.getStatus()))
            throw new BusinessRuleException(
                    "Cannot update a " + sip.getStatus() + " SIP.");

        // Validate and apply changes — only update fields that were provided
        if (dto.getSipName() != null && !dto.getSipName().trim().isEmpty())
            sip.setSipName(dto.getSipName().trim());

        if (dto.getMonthlyAmount() != null) {
            if (dto.getMonthlyAmount().compareTo(BigDecimal.ZERO) <= 0)
                throw new BusinessRuleException(
                        "Monthly amount must be greater than 0.");
            sip.setMonthlyAmount(dto.getMonthlyAmount());
        }

        if (dto.getSipDay() != null) {
            if (dto.getSipDay() < 1 || dto.getSipDay() > 28)
                throw new BusinessRuleException(
                        "SIP debit date must be between 1 and 28.");
            sip.setSipDay(dto.getSipDay());
        }

        if (dto.getDurationMonths() != null) {
            if (dto.getDurationMonths() < 1)
                throw new BusinessRuleException(
                        "Duration must be at least 1 month.");
            sip.setDurationMonths(dto.getDurationMonths());
        }

        if (dto.getStepUpPct() != null) {
            if (!"step_up".equals(sip.getSipType()))
                throw new BusinessRuleException(
                        "stepUpPct can only be set for step_up SIPs.");
            if (dto.getStepUpPct().compareTo(BigDecimal.ZERO) <= 0)
                throw new BusinessRuleException(
                        "Step-up percentage must be greater than 0.");
            sip.setStepUpPct(dto.getStepUpPct());
        }

        return sipRepo.save(sip);
    }

    // ── READ ──────────────────────────────────────────────────────────────────

    @Override
    public Sip getById(UUID id) {
        return sipRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("SIP", id));
    }

    @Override
    public Sip getByIdForAccount(UUID sipId, UUID accountId) {
        Sip sip = getById(sipId);
        if (!sip.getAccountId().equals(accountId))
            throw new BusinessRuleException(
                    "Access denied. This SIP does not belong to your account.");
        return sip;
    }

    @Override
    public List<Sip> getByAccount(UUID accountId) {
        return sipRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId);
    }

    @Override
    public List<Sip> getAll() {
        return sipRepo.findByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    @Override
    public List<Sip> getByStatus(String status) {
        return sipRepo.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status);
    }

    // ── UNIFIED STATUS ────────────────────────────────────────────────────────
    @Override
    @Transactional
    public Sip updateSipStatus(UUID id, UpdateSipStatusDTO dto) {
        return switch (dto.getStatus()) {
            case "paused"    -> pause(id);
            case "active"    -> resume(id);
            case "cancelled" -> cancel(id);
            case "completed" -> complete(id);
            default -> throw new BusinessRuleException(
                    "Invalid status: " + dto.getStatus());
        };
    }

    // ── STATUS TRANSITIONS ────────────────────────────────────────────────────
    @Override @Transactional
    public Sip pause(UUID id)    { return transition(id, "paused",    "active"); }

    @Override @Transactional
    public Sip resume(UUID id)   { return transition(id, "active",    "paused"); }

    @Override @Transactional
    public Sip complete(UUID id) { return transition(id, "completed", null); }

    @Override
    @Transactional
    public Sip cancel(UUID id) {
        Sip s = getById(id);
        if ("cancelled".equals(s.getStatus()) || "completed".equals(s.getStatus()))
            throw new BusinessRuleException("SIP is already " + s.getStatus() + ".");
        int rows = sipRepo.updateStatus(id, "cancelled", s.getRowVersion());
        if (rows == 0) throw new StaleVersionException("SIP");
        return getById(id);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void delete(UUID id) {
        getById(id);
        sipRepo.softDelete(id, LocalDateTime.now());
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private Sip transition(UUID id, String newStatus, String requiredCurrent) {
        Sip s = getById(id);
        if (requiredCurrent != null && !requiredCurrent.equals(s.getStatus()))
            throw new BusinessRuleException(
                    "SIP must be '" + requiredCurrent
                    + "' to transition to '" + newStatus
                    + "'. Current status: " + s.getStatus());
        if (newStatus.equals(s.getStatus()))
            throw new BusinessRuleException("SIP is already " + newStatus + ".");
        int rows = sipRepo.updateStatus(id, newStatus, s.getRowVersion());
        if (rows == 0) throw new StaleVersionException("SIP");
        audit("SIP_STATUS_CHANGED", "sip", id,
              "{\"status\":\"" + s.getStatus() + "\"}",
              "{\"status\":\"" + newStatus + "\"}"); 
        return getById(id);
    }

    // ── AUDIT HELPER ──────────────────────────────────────────────────────────
    private void audit(String action, String entityType,
                       UUID entityId, String oldValues, String newValues) {
        try {
            UUID actorId = null;
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null) {
                try { actorId = UUID.fromString(auth.getName()); }
                catch (Exception ignored) {}
            }
            CreateAuditLogDTO al = new CreateAuditLogDTO();
            al.setActorId(actorId);
            al.setActorType(actorId != null ? "admin" : "system");
            al.setAction(action);
            al.setEntityType(entityType);
            al.setEntityId(entityId);
            al.setOldValues(oldValues);
            al.setNewValues(newValues);
            auditLogService.log(al);
        } catch (Exception ignored) {
            // audit failure must never break the main action
        }
    }

}
