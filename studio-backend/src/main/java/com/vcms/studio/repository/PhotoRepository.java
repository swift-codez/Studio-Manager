package com.vcms.studio.repository;

import com.vcms.studio.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {

    List<Photo> findByFolderId(UUID folderId);

    Page<Photo> findByFolderId(UUID folderId, Pageable pageable);

    void deleteByFolder_Id(UUID folderId);

    // Count photos in a specific folder
    long countByFolderId(UUID folderId);

    // Count photos across all folders in an event
    @Query("SELECT COUNT(p) FROM Photo p WHERE p.folder.event.id = :eventId")
    long countByEventId(@Param("eventId") UUID eventId);

    // Sum of original file sizes for a photographer across all their photos
    @Query("""
        SELECT COALESCE(SUM(p.originalSize), 0)
        FROM Photo p
        WHERE p.folder.event.client.photographer.id = :photographerId
    """)
    long sumOriginalSizeByPhotographerId(@Param("photographerId") UUID photographerId);

    long countByOriginalUrl(String originalUrl);

    long countByCompressedUrl(String compressedUrl);
}