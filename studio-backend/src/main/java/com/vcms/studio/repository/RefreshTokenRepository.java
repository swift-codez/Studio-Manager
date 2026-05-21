package com.vcms.studio.repository;

import com.vcms.studio.entity.Photographer;
import com.vcms.studio.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByToken(String token);
    void deleteByPhotographerId(UUID photographerId);

    @Transactional
    void deleteByPhotographer(Photographer photographer);
}