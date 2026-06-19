package com.vcms.studio.repository;

import com.vcms.studio.entity.PhotoSelection;
import com.vcms.studio.entity.Photographer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotographerRepository extends JpaRepository<Photographer, UUID> {

    Optional<Photographer> findByUsername(String username);

    Optional<Photographer> findByPhoneNumber(String phoneNumber);

    // Kept for contact/invoicing lookups — no longer used for auth
    Optional<Photographer> findByEmail(String email);

    @Modifying
    @Transactional
    @Query("UPDATE Photographer p SET p.totalStorageBytes = p.totalStorageBytes + :delta WHERE p.id = :id")
    void incrementStorage(@Param("id") UUID id, @Param("delta") long delta);

    @Modifying
    @Transactional
    @Query("UPDATE Photographer p SET p.totalStorageBytes = GREATEST(0, p.totalStorageBytes - :delta) WHERE p.id = :id")
    void decrementStorage(@Param("id") UUID id, @Param("delta") long delta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Photographer p WHERE p.id = :id")
    Optional<Photographer> findByIdForUpdate(@Param("id") UUID id);
}
