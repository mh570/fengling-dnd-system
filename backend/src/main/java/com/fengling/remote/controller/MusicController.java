package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.MusicFolder;
import com.fengling.remote.entity.MusicTrack;
import com.fengling.remote.service.MusicService;
import com.fengling.remote.service.MusicManagementService;
import com.fengling.remote.service.KuGouLoginService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;

/**
 * 音乐搜索控制器 - 代理酷狗音乐搜索
 */
@RestController
@RequestMapping("/api/music")
@RequiredArgsConstructor
public class MusicController {

    private static final Logger log = LoggerFactory.getLogger(MusicController.class);

    private final MusicService musicService;
    private final MusicManagementService musicManagementService;
    private final KuGouLoginService kuGouLoginService;

    // ==================== 搜索歌曲 ====================

    /**
     * 搜索歌曲
     */
    @GetMapping("/search")
    public ApiResponse<List<Map<String, Object>>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        try {
            List<Map<String, Object>> results = musicService.search(keyword, page, pageSize);
            return ApiResponse.success(results);
        } catch (Exception e) {
            return ApiResponse.error("搜索失败: " + e.getMessage());
        }
    }

    /**
     * 获取歌曲播放URL
     * @param hash 歌曲hash
     * @param albumId 专辑ID，用于VIP歌曲获取（可选）
     */
    @GetMapping("/url/{hash}")
    public ApiResponse<Map<String, String>> getPlayUrl(
            @PathVariable String hash,
            @RequestParam(required = false) String albumId) {
        try {
            Map<String, String> result = musicService.getPlayUrl(hash, albumId);
            if (result == null || result.get("url") == null) {
                return ApiResponse.error(404, "无法获取播放地址，该歌曲可能需要VIP");
            }
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error("获取播放地址失败: " + e.getMessage());
        }
    }

    /**
     * 获取歌曲播放URL - 支持多个音质hash
     * hash320: 高音质hash (320k)
     * hash128: 标准音质hash (128k)
     * sqhash: 超品音质hash
     * albumId: 用于VIP歌曲获取
     */
    @GetMapping("/url-multi")
    public ApiResponse<Map<String, String>> getPlayUrlMulti(
            @RequestParam(required = false) String hash320,
            @RequestParam(required = false) String hash128,
            @RequestParam(required = false) String sqhash,
            @RequestParam(required = false) String albumId) {
        try {
            // 优先尝试多个音质：SQ > 320 > 128
            String hashToTry = sqhash != null && !sqhash.isEmpty() ? sqhash :
                    (hash320 != null && !hash320.isEmpty() ? hash320 :
                            (hash128 != null && !hash128.isEmpty() ? hash128 : null));

            if (hashToTry != null) {
                // 使用代理模式（公网 + MoeKoe）
                Map<String, String> result = musicService.getPlayUrlWithProxy(hashToTry, "320");
                if (result != null && result.get("url") != null) {
                    return ApiResponse.success(result);
                }
            }

            return ApiResponse.error(404, "无法获取播放地址，该歌曲可能需要VIP");
        } catch (Exception e) {
            return ApiResponse.error("获取播放地址失败: " + e.getMessage());
        }
    }

    // ==================== 文件夹管理 ====================

    /**
     * 获取所有文件夹
     */
    @GetMapping("/folders")
    public ApiResponse<List<MusicFolder>> getAllFolders() {
        try {
            List<MusicFolder> folders = musicManagementService.getAllFolders();
            return ApiResponse.success(folders);
        } catch (Exception e) {
            return ApiResponse.error("获取文件夹失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件夹详情
     */
    @GetMapping("/folders/{folderId}")
    public ApiResponse<MusicFolder> getFolder(@PathVariable String folderId) {
        try {
            MusicFolder folder = musicManagementService.getFolder(folderId);
            if (folder == null) {
                return ApiResponse.error(404, "文件夹不存在");
            }
            return ApiResponse.success(folder);
        } catch (Exception e) {
            return ApiResponse.error("获取文件夹详情失败: " + e.getMessage());
        }
    }

    /**
     * 创建文件夹
     */
    @PostMapping("/folders")
    public ApiResponse<MusicFolder> createFolder(@RequestBody Map<String, String> request) {
        try {
            String name = request.get("name");
            String type = request.get("type");
            String parentId = request.get("parentId");

            if (name == null || name.trim().isEmpty()) {
                return ApiResponse.error(400, "文件夹名称不能为空");
            }

            MusicFolder folder = musicManagementService.createFolder(name, type, parentId);
            return ApiResponse.success(folder);
        } catch (Exception e) {
            return ApiResponse.error("创建文件夹失败: " + e.getMessage());
        }
    }

    /**
     * 更新文件夹
     */
    @PutMapping("/folders/{folderId}")
    public ApiResponse<MusicFolder> updateFolder(@PathVariable String folderId, @RequestBody Map<String, String> request) {
        try {
            String name = request.get("name");
            if (name == null || name.trim().isEmpty()) {
                return ApiResponse.error(400, "文件夹名称不能为空");
            }

            MusicFolder folder = musicManagementService.updateFolder(folderId, name);
            if (folder == null) {
                return ApiResponse.error(404, "文件夹不存在");
            }
            return ApiResponse.success(folder);
        } catch (Exception e) {
            return ApiResponse.error("更新文件夹失败: " + e.getMessage());
        }
    }

    /**
     * 删除文件夹
     */
    @DeleteMapping("/folders/{folderId}")
    public ApiResponse<Void> deleteFolder(@PathVariable String folderId) {
        try {
            boolean success = musicManagementService.deleteFolder(folderId);
            if (!success) {
                return ApiResponse.error(400, "无法删除系统默认文件夹");
            }
            return ApiResponse.success(null);
        } catch (Exception e) {
            return ApiResponse.error("删除文件夹失败: " + e.getMessage());
        }
    }

    // ==================== 曲目管理 ====================

    /**
     * 获取所有曲目
     */
    @GetMapping("/tracks")
    public ApiResponse<List<MusicTrack>> getAllTracks() {
        try {
            List<MusicTrack> tracks = musicManagementService.getAllTracks();
            return ApiResponse.success(tracks);
        } catch (Exception e) {
            return ApiResponse.error("获取曲目列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定文件夹的曲目
     */
    @GetMapping("/tracks/folder/{folderId}")
    public ApiResponse<List<MusicTrack>> getTracksByFolder(@PathVariable String folderId) {
        try {
            List<MusicTrack> tracks = musicManagementService.getTracksByFolder(folderId);
            return ApiResponse.success(tracks);
        } catch (Exception e) {
            return ApiResponse.error("获取曲目列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取曲目详情
     */
    @GetMapping("/tracks/{trackId}")
    public ApiResponse<MusicTrack> getTrack(@PathVariable String trackId) {
        try {
            MusicTrack track = musicManagementService.getTrack(trackId);
            if (track == null) {
                return ApiResponse.error(404, "曲目不存在");
            }
            return ApiResponse.success(track);
        } catch (Exception e) {
            return ApiResponse.error("获取曲目详情失败: " + e.getMessage());
        }
    }

    /**
     * 添加曲目
     */
    @PostMapping("/tracks")
    public ApiResponse<MusicTrack> addTrack(@RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String artist = (String) request.get("artist");
            String url = (String) request.get("url");
            String folderId = (String) request.get("folderId");
            String source = (String) request.get("source");
            String onlineHash = (String) request.get("onlineHash");
            Integer duration = request.get("duration") != null ? ((Number) request.get("duration")).intValue() : 0;

            if (name == null || name.trim().isEmpty()) {
                return ApiResponse.error(400, "曲目名称不能为空");
            }
            if (url == null || url.trim().isEmpty()) {
                return ApiResponse.error(400, "播放地址不能为空");
            }

            MusicTrack track = musicManagementService.addTrack(name, artist, url, folderId, source, onlineHash, duration);
            return ApiResponse.success(track);
        } catch (Exception e) {
            return ApiResponse.error("添加曲目失败: " + e.getMessage());
        }
    }

    /**
     * 上传本地音乐文件
     */
    @PostMapping("/upload")
    public ApiResponse<Map<String, String>> uploadMusicFile(@RequestParam("file") MultipartFile file, @RequestParam("folderId") String folderId) {
        try {
            if (file.isEmpty()) {
                return ApiResponse.error(400, "文件不能为空");
            }

            // 检查文件类型
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null ? originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase() : "";
            if (!extension.matches("\\.(mp3|wav|flac|aac|ogg|m4a)$")) {
                return ApiResponse.error(400, "不支持的音乐格式");
            }

            // 生成唯一文件名
            String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
            String uploadDir = System.getProperty("user.dir") + "/resources/music/";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            File destFile = new File(uploadDir + fileName);
            file.transferTo(destFile);

            // 返回访问URL
            String url = "/resources/music/" + fileName;
            Map<String, String> result = new LinkedHashMap<>();
            result.put("url", url);
            result.put("name", originalFilename != null ? originalFilename.replace(extension, "") : "未知");

            log.info("文件上传成功: {}", url);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("文件上传失败: {}", e.getMessage());
            return ApiResponse.error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 更新曲目
     */
    @PutMapping("/tracks/{trackId}")
    public ApiResponse<MusicTrack> updateTrack(@PathVariable String trackId, @RequestBody Map<String, String> request) {
        try {
            MusicTrack track = musicManagementService.updateTrack(trackId, request.get("name"), request.get("artist"), request.get("folderId"));
            if (track == null) {
                return ApiResponse.error(404, "曲目不存在");
            }
            return ApiResponse.success(track);
        } catch (Exception e) {
            return ApiResponse.error("更新曲目失败: " + e.getMessage());
        }
    }

    /**
     * 移动曲目到其他文件夹
     */
    @PutMapping("/tracks/{trackId}/move")
    public ApiResponse<MusicTrack> moveTrack(@PathVariable String trackId, @RequestBody Map<String, String> request) {
        try {
            String targetFolderId = request.get("folderId");
            if (targetFolderId == null || targetFolderId.trim().isEmpty()) {
                return ApiResponse.error(400, "目标文件夹不能为空");
            }

            MusicTrack track = musicManagementService.moveTrack(trackId, targetFolderId);
            if (track == null) {
                return ApiResponse.error(404, "曲目不存在");
            }
            return ApiResponse.success(track);
        } catch (Exception e) {
            return ApiResponse.error("移动曲目失败: " + e.getMessage());
        }
    }

    /**
     * 删除曲目
     */
    @DeleteMapping("/tracks/{trackId}")
    public ApiResponse<Void> deleteTrack(@PathVariable String trackId) {
        try {
            boolean success = musicManagementService.deleteTrack(trackId);
            if (!success) {
                return ApiResponse.error(400, "删除失败");
            }
            return ApiResponse.success(null);
        } catch (Exception e) {
            return ApiResponse.error("删除曲目失败: " + e.getMessage());
        }
    }

    /**
     * 从在线搜索添加曲目到指定文件夹
     */
    @PostMapping("/tracks/from-online")
    public ApiResponse<MusicTrack> addOnlineTrack(@RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String artist = (String) request.get("artist");
            String url = (String) request.get("url");
            String folderId = (String) request.get("folderId");
            String hash = (String) request.get("hash");
            Integer duration = request.get("duration") != null ? ((Number) request.get("duration")).intValue() : 0;

            MusicTrack track = musicManagementService.addOnlineTrack(name, artist, url, folderId, hash, duration);
            return ApiResponse.success(track);
        } catch (Exception e) {
            return ApiResponse.error("添加在线曲目失败: " + e.getMessage());
        }
    }

    // ==================== 酷狗登录（手机号+验证码）====================

    /**
     * 发送手机验证码
     */
    @GetMapping("/login/sendcode")
    public ApiResponse<Map<String, Object>> sendVerifyCode(@RequestParam String mobile) {
        try {
            Map<String, Object> result = kuGouLoginService.sendVerifyCode(mobile);
            if (Boolean.TRUE.equals(result.get("success"))) {
                return ApiResponse.success(result);
            } else {
                return ApiResponse.error(400, (String) result.get("message"));
            }
        } catch (Exception e) {
            return ApiResponse.error("发送验证码失败: " + e.getMessage());
        }
    }

    /**
     * 手机号验证码登录
     */
    @GetMapping("/login/verifycode")
    public ApiResponse<Map<String, Object>> loginWithCode(@RequestParam String mobile, @RequestParam String code) {
        try {
            Map<String, Object> result = kuGouLoginService.loginWithCode(mobile, code);
            if (Boolean.TRUE.equals(result.get("loggedIn"))) {
                return ApiResponse.success(result);
            } else {
                return ApiResponse.error(400, (String) result.get("message"));
            }
        } catch (Exception e) {
            return ApiResponse.error("登录失败: " + e.getMessage());
        }
    }

    /**
     * 获取登录状态
     */
    @GetMapping("/login/status")
    public ApiResponse<Map<String, Object>> getLoginStatus() {
        try {
            Map<String, Object> status = kuGouLoginService.getLoginStatus();
            return ApiResponse.success(status);
        } catch (Exception e) {
            return ApiResponse.error("获取状态失败: " + e.getMessage());
        }
    }
}