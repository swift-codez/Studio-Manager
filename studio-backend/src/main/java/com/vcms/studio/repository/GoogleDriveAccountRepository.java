package com.vcms.studio.repository;

import com.vcms.studio.entity.GoogleDriveAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GoogleDriveAccountRepository
        extends JpaRepository<GoogleDriveAccount, UUID> {

    Optional<GoogleDriveAccount> findByPhotographerId(UUID photographerId);

    // Kept for any legacy callers — prefer findByPhotographerId
    Optional<GoogleDriveAccount> findByPhotographerEmail(String email);

}