package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.service.interfaces.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RoleServiceImpl implements RoleService {

    @Autowired private RoleRepository roleRepo;

    @Override public Role getById(UUID id)      { return roleRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Role", id)); }
    @Override public Role getByName(String name){ return roleRepo.findByName(name).orElseThrow(() -> new ResourceNotFoundException("Role", name)); }
    @Override public List<Role> getAll()        { return roleRepo.findAllByOrderByNameAsc(); }
}
