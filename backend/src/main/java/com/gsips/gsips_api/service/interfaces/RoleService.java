package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.entity.Role;
import java.util.List;
import java.util.UUID;

public interface RoleService {
    Role getById(UUID id);
    Role getByName(String name);
    List<Role> getAll();
}
