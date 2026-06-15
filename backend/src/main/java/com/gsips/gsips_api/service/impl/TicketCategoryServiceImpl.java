package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateTicketCategoryDTO;
import com.gsips.gsips_api.entity.TicketCategory;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.TicketCategoryRepository;
import com.gsips.gsips_api.service.interfaces.TicketCategoryService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TicketCategoryServiceImpl implements TicketCategoryService {

    @Autowired private TicketCategoryRepository categoryRepo;

    @Override
    @Transactional
    public TicketCategory create(CreateTicketCategoryDTO dto) {
        categoryRepo.findByName(dto.getName())
                .ifPresent(c -> { throw new DuplicateResourceException("Category '" + dto.getName() + "' already exists."); });
        TicketCategory c = new TicketCategory();
        c.setName(dto.getName().trim());
        return categoryRepo.save(c);
    }

    @Override public TicketCategory getById(UUID id) { return categoryRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("TicketCategory", id)); }
    @Override public List<TicketCategory> getAll()   { return categoryRepo.findAllByOrderByNameAsc(); }
}
