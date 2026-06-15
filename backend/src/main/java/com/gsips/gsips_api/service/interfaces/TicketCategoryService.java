package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateTicketCategoryDTO;
import com.gsips.gsips_api.entity.TicketCategory;
import java.util.List;
import java.util.UUID;

public interface TicketCategoryService {
    TicketCategory create(CreateTicketCategoryDTO dto);
    TicketCategory getById(UUID id);
    List<TicketCategory> getAll();
}
