package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {

    // findByName — replaces findByName(String)
    Optional<Role> findByName(String name);

    // findAll ordered — replaces findAll()
    List<Role> findAllByOrderByNameAsc();
}
