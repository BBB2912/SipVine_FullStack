package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Fund;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.FundRepository;
import com.gsips.gsips_api.service.interfaces.FundService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class FundServiceImpl implements FundService {
    @Autowired private AuditLogService auditLogService;


    @Autowired private FundRepository fundRepo;

    @Override
    @Transactional
    public Fund create(CreateFundDTO dto) {
        if (fundRepo.existsByAmfiSchemeCode(dto.getAmfiSchemeCode().trim()))
            throw new DuplicateResourceException(
                    "A fund with AMFI code '" + dto.getAmfiSchemeCode() + "' already exists.");
        Fund f = new Fund();
        f.setAmfiSchemeCode(dto.getAmfiSchemeCode().trim());
        f.setAmfiSchemeName(dto.getAmfiSchemeName().trim());
        f.setIsinGrowth(dto.getIsinGrowth());
        f.setAmcName(dto.getAmcName());
        f.setFundType(dto.getFundType());
        f.setCurrentNav(dto.getCurrentNav());
        f.setCurrentNavDate(dto.getCurrentNavDate() != null ? dto.getCurrentNavDate() : LocalDate.now());
        f.setActive(true);
        Fund saved = fundRepo.save(f);
        audit("FUND_CREATED", "fund", saved.getId(), null,
              "{\"name\":\"" + dto.getAmfiSchemeName() + "\",\"code\":\"" + dto.getAmfiSchemeCode() + "\",\"type\":\"" + dto.getFundType() + "\"}"); 
        return saved;
    }

    @Override
    public Fund getById(UUID id) {
        return fundRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fund", id));
    }

    @Override
    public Fund getByAmfiCode(String code) {
        return fundRepo.findByAmfiSchemeCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Fund", code));
    }

    @Override
    public List<Fund> search(String keyword) {
        if (keyword == null || keyword.isBlank())
            throw new BusinessRuleException("Search keyword cannot be empty.");
        return fundRepo.searchByName(keyword.trim());
    }

    @Override
    public List<Fund> getAllActive() { return fundRepo.findByIsActiveTrueOrderByAmfiSchemeNameAsc(); }

    @Override
    public List<Fund> getAll() { return fundRepo.findAll(); }

    @Override
    @Transactional
    public Fund updateNav(UUID id, UpdateNavDTO dto) {
        getById(id); // existence check
        fundRepo.updateNav(id, dto.getNav(),
                dto.getNavDate() != null ? dto.getNavDate() : LocalDate.now());
        return getById(id);
    }

    @Override
    @Transactional
    public Fund setActive(UUID id, SetActiveDTO dto) {
        Fund existing = getById(id);
        fundRepo.setActive(id, dto.getActive());
        String fAction = Boolean.TRUE.equals(dto.getActive()) ? "FUND_ACTIVATED" : "FUND_DEACTIVATED";
        audit(fAction, "fund", id,
              "{\"isActive\":" + existing.isActive() + "}",
              "{\"isActive\":" + dto.getActive() + "}"); 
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
