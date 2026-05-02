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
            Long photoId,
            Long tokenId
    );

    List<PhotoSelection> findByTokenId(Long tokenId);

    List<PhotoSelection> findByTokenIdAndStatusAndPhoto_Folder_Id(
            Long tokenId,
            SelectionStatus status,
            Long folderId
    );

    List<PhotoSelection> findByTokenIdAndPhoto_Folder_Id(
            Long tokenId,
            Long folderId
    );

}
