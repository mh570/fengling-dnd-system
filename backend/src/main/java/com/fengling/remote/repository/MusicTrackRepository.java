package com.fengling.remote.repository;

import com.fengling.remote.entity.MusicTrack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MusicTrackRepository extends JpaRepository<MusicTrack, Long> {

    MusicTrack findByTrackId(String trackId);

    List<MusicTrack> findByFolderIdOrderBySortOrderAsc(String folderId);

    List<MusicTrack> findAllByOrderBySortOrderAsc();

    void deleteByTrackId(String trackId);

    void deleteByFolderId(String folderId);
}