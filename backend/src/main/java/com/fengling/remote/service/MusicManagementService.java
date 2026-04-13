package com.fengling.remote.service;

import com.fengling.remote.entity.MusicFolder;
import com.fengling.remote.entity.MusicTrack;
import com.fengling.remote.repository.MusicFolderRepository;
import com.fengling.remote.repository.MusicTrackRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MusicManagementService {

    private final MusicFolderRepository folderRepository;
    private final MusicTrackRepository trackRepository;

    /**
     * 初始化默认文件夹
     */
    @Transactional
    public void initDefaultFolders() {
        // 创建默认文件夹（如果不存在）
        if (folderRepository.findByFolderId("default") == null) {
            MusicFolder defaultFolder = MusicFolder.builder()
                    .folderId("default")
                    .name("默认")
                    .type("DEFAULT")
                    .sortOrder(0)
                    .build();
            folderRepository.save(defaultFolder);
            log.info("创建默认音乐文件夹");
        }

        if (folderRepository.findByFolderId("local") == null) {
            MusicFolder localFolder = MusicFolder.builder()
                    .folderId("local")
                    .name("本地音乐")
                    .type("LOCAL")
                    .sortOrder(1)
                    .build();
            folderRepository.save(localFolder);
            log.info("创建本地音乐文件夹");
        }

        if (folderRepository.findByFolderId("dnd") == null) {
            MusicFolder dndFolder = MusicFolder.builder()
                    .folderId("dnd")
                    .name("DND 音乐")
                    .type("DND")
                    .sortOrder(2)
                    .build();
            folderRepository.save(dndFolder);
            log.info("创建DND音乐文件夹");
        }
    }

    // ==================== 文件夹 CRUD ====================

    /**
     * 获取所有文件夹
     */
    public List<MusicFolder> getAllFolders() {
        return folderRepository.findAllByOrderBySortOrderAsc();
    }

    /**
     * 获取指定类型的文件夹
     */
    public List<MusicFolder> getFoldersByType(String type) {
        return folderRepository.findByTypeOrderBySortOrderAsc(type);
    }

    /**
     * 获取文件夹详情
     */
    public MusicFolder getFolder(String folderId) {
        return folderRepository.findByFolderId(folderId);
    }

    /**
     * 创建文件夹
     */
    @Transactional
    public MusicFolder createFolder(String name, String type, String parentId) {
        MusicFolder folder = MusicFolder.builder()
                .folderId(UUID.randomUUID().toString().replace("-", "").substring(0, 16))
                .name(name)
                .type(type != null ? type : "DEFAULT")
                .parentId(parentId)
                .sortOrder((int) (folderRepository.count() + 1))
                .build();
        return folderRepository.save(folder);
    }

    /**
     * 更新文件夹
     */
    @Transactional
    public MusicFolder updateFolder(String folderId, String name) {
        MusicFolder folder = folderRepository.findByFolderId(folderId);
        if (folder != null) {
            folder.setName(name);
            return folderRepository.save(folder);
        }
        return null;
    }

    /**
     * 删除文件夹（同时删除所有曲目）
     */
    @Transactional
    public boolean deleteFolder(String folderId) {
        // 不能删除默认文件夹
        if ("default".equals(folderId) || "local".equals(folderId) || "dnd".equals(folderId)) {
            log.warn("不能删除系统默认文件夹: {}", folderId);
            return false;
        }

        // 删除文件夹下的所有曲目
        trackRepository.deleteByFolderId(folderId);
        // 删除文件夹
        folderRepository.deleteByFolderId(folderId);
        return true;
    }

    // ==================== 曲目 CRUD ====================

    /**
     * 获取所有曲目
     */
    public List<MusicTrack> getAllTracks() {
        return trackRepository.findAllByOrderBySortOrderAsc();
    }

    /**
     * 获取指定文件夹的曲目
     */
    public List<MusicTrack> getTracksByFolder(String folderId) {
        return trackRepository.findByFolderIdOrderBySortOrderAsc(folderId);
    }

    /**
     * 获取曲目详情
     */
    public MusicTrack getTrack(String trackId) {
        return trackRepository.findByTrackId(trackId);
    }

    /**
     * 添加曲目
     */
    @Transactional
    public MusicTrack addTrack(String name, String artist, String url, String folderId, String source, String onlineHash, Integer duration) {
        // 如果没有指定文件夹，默认添加到 DEFAULT
        if (folderId == null || folderId.isEmpty()) {
            folderId = "default";
        }

        MusicTrack track = MusicTrack.builder()
                .trackId(UUID.randomUUID().toString().replace("-", "").substring(0, 16))
                .name(name)
                .artist(artist)
                .url(url)
                .folderId(folderId)
                .source(source != null ? source : "LOCAL")
                .onlineHash(onlineHash)
                .duration(duration != null ? duration : 0)
                .sortOrder((int) (trackRepository.count() + 1))
                .build();
        return trackRepository.save(track);
    }

    /**
     * 批量添加曲目
     */
    @Transactional
    public void addTracks(List<MusicTrack> tracks) {
        trackRepository.saveAll(tracks);
    }

    /**
     * 更新曲目
     */
    @Transactional
    public MusicTrack updateTrack(String trackId, String name, String artist, String folderId) {
        MusicTrack track = trackRepository.findByTrackId(trackId);
        if (track != null) {
            if (name != null) track.setName(name);
            if (artist != null) track.setArtist(artist);
            if (folderId != null) track.setFolderId(folderId);
            return trackRepository.save(track);
        }
        return null;
    }

    /**
     * 移动曲目到其他文件夹
     */
    @Transactional
    public MusicTrack moveTrack(String trackId, String targetFolderId) {
        MusicTrack track = trackRepository.findByTrackId(trackId);
        if (track != null) {
            track.setFolderId(targetFolderId);
            return trackRepository.save(track);
        }
        return null;
    }

    /**
     * 删除曲目
     * LOCAL 曲目同时删除服务器上的 UUID 文件
     */
    @Transactional
    public boolean deleteTrack(String trackId) {
        MusicTrack track = trackRepository.findByTrackId(trackId);
        if (track != null && "LOCAL".equals(track.getSource()) && track.getUrl() != null
                && track.getUrl().startsWith("/resources/music/")) {
            // 删除本地 UUID 文件
            String fileName = track.getUrl().substring("/resources/music/".length());
            String musicDir = System.getProperty("user.dir") + "/resources/music/";
            File file = new File(musicDir + fileName);
            if (file.exists()) {
                boolean deleted = file.delete();
                log.info("删除本地音乐文件: {} -> {}", fileName, deleted ? "成功" : "失败");
            }
        }
        trackRepository.deleteByTrackId(trackId);
        return true;
    }

    /**
     * 批量删除曲目
     * LOCAL 曲目同时删除服务器上的 UUID 文件
     */
    @Transactional
    public void deleteTracks(List<String> trackIds) {
        for (String trackId : trackIds) {
            deleteTrack(trackId);
        }
    }

    /**
     * 从在线搜索添加曲目到指定文件夹
     */
    @Transactional
    public MusicTrack addOnlineTrack(String name, String artist, String url, String folderId, String hash, Integer duration) {
        return addTrack(name, artist, url, folderId, "ONLINE", hash, duration);
    }
}