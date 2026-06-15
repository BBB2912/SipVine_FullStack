package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.TicketCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketCategoryRepository extends JpaRepository<TicketCategory, UUID> {

    // findByName — replaces findByName(String)
    Optional<TicketCategory> findByName(String name);

    // findAll ordered — replaces findAll()
    List<TicketCategory> findAllByOrderByNameAsc();
}
