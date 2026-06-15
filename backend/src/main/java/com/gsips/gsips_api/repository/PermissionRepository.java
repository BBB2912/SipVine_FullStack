package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    // findByPageKey — replaces findByPageKey(String)
    Optional<Permission> findByPageKey(String pageKey);

    // findAll ordered — replaces findAll()
    List<Permission> findAllByOrderByPageKeyAsc();
}
