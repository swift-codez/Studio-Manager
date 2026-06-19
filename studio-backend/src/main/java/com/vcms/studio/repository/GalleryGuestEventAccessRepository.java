package com.vcms.studio.repository;

import com.vcms.studio.entity.GalleryGuestEventAccess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GalleryGuestEventAccessRepository extends JpaRepository<GalleryGuestEventAccess, UUID> {

    Optional<GalleryGuestEventAccess> findByGuestIdAndEventId(UUID guestId, UUID eventId);

    boolean existsByGuestIdAndEventId(UUID guestId, UUID eventId);
}
