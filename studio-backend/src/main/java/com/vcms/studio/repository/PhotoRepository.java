package com.vcms.studio.repository;

import com.vcms.studio.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    List<Photo> findByFolderId(Long folderId);

    void deleteByFolder_Id(Long folderId);

    // Count photos in a specific folder
    long countByFolderId(Long folderId);

    // Count photos across all folders in an event
    @Query("SELECT COUNT(p) FROM Photo p WHERE p.folder.event.id = :eventId")
    long countByEventId(@Param("eventId") Long eventId);

    // Sum of original file sizes for a photographer across all their photos
    @Query("""
        SELECT COALESCE(SUM(p.originalSize), 0)
        FROM Photo p
        WHERE p.folder.event.client.photographer.id = :photographerId
    """)
    long sumOriginalSizeByPhotographerId(@Param("photographerId") Long photographerId);
}