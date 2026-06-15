package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipStatusDTO;
import com.gsips.gsips_api.entity.Sip;
import java.util.List;
import java.util.UUID;

public interface SipService {

    // Create
    Sip create(CreateSipDTO dto);

    // Update — investor edits own SIP
    Sip update(UUID id, UpdateSipDTO dto);

    // Read
    Sip getById(UUID id);
    Sip getByIdForAccount(UUID sipId, UUID accountId);
    List<Sip> getByAccount(UUID accountId);
    List<Sip> getAll();
    List<Sip> getByStatus(String status);

    // Status transitions
    Sip updateSipStatus(UUID id, UpdateSipStatusDTO dto);
    Sip pause(UUID id);
    Sip resume(UUID id);
    Sip cancel(UUID id);
    Sip complete(UUID id);

    // Delete
    void delete(UUID id);
}
