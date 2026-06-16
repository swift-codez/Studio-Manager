package com.vcms.studio.repository;

import com.vcms.studio.entity.PhotoSelection;
import com.vcms.studio.enums.SelectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotoSelectionRepository
        extends JpaRepository<PhotoSelection, Long> {

    Optional<PhotoSelection> findByPhotoIdAndTokenId(
            UUID photoId,
            UUID tokenId
    );

    List<PhotoSelection> findByTokenId(UUID tokenId);

    List<PhotoSelection> findByTokenIdAndStatusAndPhoto_Folder_Id(
            UUID tokenId,
            SelectionStatus status,
            UUID folderId
    );

    List<PhotoSelection> findByTokenIdAndPhoto_Folder_Id(
            UUID tokenId,
            UUID folderId
    );

    void deleteByPhotoId(UUID photoId);

}
