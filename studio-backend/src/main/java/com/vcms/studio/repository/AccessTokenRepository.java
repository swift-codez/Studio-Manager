package com.vcms.studio.repository;

import com.vcms.studio.entity.AccessToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AccessTokenRepository extends JpaRepository<AccessToken, UUID> {

    Optional<AccessToken> findByToken(String token);

    void deleteByEventId(UUID eventId);
}
