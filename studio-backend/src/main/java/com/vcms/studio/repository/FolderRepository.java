package com.vcms.studio.repository;

import com.vcms.studio.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<Folder, UUID> {

    List<Folder> findByEventId(UUID eventId);

    Folder findByParentFolder_Id(UUID parentFolderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Folder f WHERE f.id = :id")
    Optional<Folder> findByIdForUpdate(@Param("id") UUID id);

}
