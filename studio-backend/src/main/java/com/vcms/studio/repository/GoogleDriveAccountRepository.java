package com.vcms.studio.repository;

import com.vcms.studio.entity.GoogleDriveAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GoogleDriveAccountRepository
        extends JpaRepository<GoogleDriveAccount, UUID> {

    Optional<GoogleDriveAccount> findByPhotographerEmail(String email);

}