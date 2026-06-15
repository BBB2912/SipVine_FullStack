package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Fund;
import java.util.List;
import java.util.UUID;

public interface FundService {
    Fund create(CreateFundDTO dto);
    Fund getById(UUID id);
    Fund getByAmfiCode(String code);
    List<Fund> search(String keyword);
    List<Fund> getAllActive();
    List<Fund> getAll();
    Fund updateNav(UUID id, UpdateNavDTO dto);
    Fund setActive(UUID id, SetActiveDTO dto);
}
