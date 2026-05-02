package com.vcms.studio.repository;

import com.vcms.studio.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    List<Photo> findByFolderId(Long folderId);
    void deleteByFolder_Id(Long folderId);

}
