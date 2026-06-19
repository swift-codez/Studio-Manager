package com.vcms.studio.repository;

import com.vcms.studio.entity.DeviceToken;
import com.vcms.studio.enums.ActorType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, UUID> {

    Optional<DeviceToken> findByToken(String token);

    @Transactional
    void deleteByActorIdAndActorType(UUID actorId, ActorType actorType);
}
