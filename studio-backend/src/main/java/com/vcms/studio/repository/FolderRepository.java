package com.vcms.studio.repository;

import com.vcms.studio.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FolderRepository extends JpaRepository<Folder, Long> {

    List<Folder> findByEventId(Long eventId);

    Folder findByParentFolder_Id(Long parentFolderId);

}
