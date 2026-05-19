package com.vcms.studio.repository;

import com.vcms.studio.entity.PhotoSelection;
import com.vcms.studio.entity.Photographer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotographerRepository extends JpaRepository<Photographer, UUID> {

    Optional<Photographer> findByEmail(String email);

}
