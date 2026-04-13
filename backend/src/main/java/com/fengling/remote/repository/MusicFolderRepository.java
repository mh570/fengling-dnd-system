package com.fengling.remote.repository;

import com.fengling.remote.entity.MusicFolder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MusicFolderRepository extends JpaRepository<MusicFolder, Long> {

    MusicFolder findByFolderId(String folderId);

    List<MusicFolder> findByTypeOrderBySortOrderAsc(String type);

    List<MusicFolder> findByParentIdOrderBySortOrderAsc(String parentId);

    List<MusicFolder> findAllByOrderBySortOrderAsc();

    void deleteByFolderId(String folderId);
}