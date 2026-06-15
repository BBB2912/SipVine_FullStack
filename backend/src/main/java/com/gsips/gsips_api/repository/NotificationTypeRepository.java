package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationTypeRepository extends JpaRepository<NotificationType, UUID> {

    // findByCode — replaces findByCode(String)
    Optional<NotificationType> findByCode(String code);

    // findAll ordered — replaces findAll()
    List<NotificationType> findAllByOrderByCodeAsc();
}
