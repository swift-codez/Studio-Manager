package com.vcms.studio.repository;

import com.vcms.studio.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<Folder, UUID> {

    List<Folder> findByEventId(UUID eventId);

    Folder findByParentFolder_Id(UUID parentFolderId);

}
