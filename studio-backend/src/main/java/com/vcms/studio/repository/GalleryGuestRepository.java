package com.vcms.studio.repository;

import com.vcms.studio.entity.GalleryGuest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GalleryGuestRepository extends JpaRepository<GalleryGuest, UUID> {

    Optional<GalleryGuest> findByPhoneNumber(String phoneNumber);
}
