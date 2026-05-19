package com.vcms.studio.repository;

import com.vcms.studio.entity.PhotographerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository extends JpaRepository<PhotographerProfile, Long> {
    Optional<PhotographerProfile> findByPhotographerId(UUID photographerId);
}