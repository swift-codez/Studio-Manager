package com.vcms.studio.repository;

import com.vcms.studio.entity.GoogleDriveAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GoogleDriveAccountRepository
        extends JpaRepository<GoogleDriveAccount, Long> {

    Optional<GoogleDriveAccount> findByPhotographerEmail(String email);

}