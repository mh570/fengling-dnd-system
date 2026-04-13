package com.fengling.remote.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 音乐搜索服务 - 调用酷狗音乐公开接口
 */
@Slf4j
@Service
public class MusicService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final KuGouLoginService kuGouLoginService;

    @Autowired
    public MusicService(RestTemplate restTemplate, ObjectMapper objectMapper, KuGouLoginService kuGouLoginService) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.kuGouLoginService = kuGouLoginService;
    }

    @PostConstruct
    public void init() {
        // 确保 RestTemplate 有 UTF-8 编码的 StringHttpMessageConverter
        restTemplate.getMessageConverters().removeIf(c -> c instanceof StringHttpMessageConverter);
        restTemplate.getMessageConverters().add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));
    }

    /**
     * 搜索歌曲 - 使用酷狗移动端搜索API
     */
    public List<Map<String, Object>> search(String keyword, int page, int pageSize) {
        try {
            String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
            String urlStr = String.format(
                "https://mobileservice.kugou.com/api/v3/search/song?keyword=%s&page=%d&pagesize=%d&plat=0&version=11666",
                encoded, page, pageSize
            );

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (Linux; Android 10; Pixel 3) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.120 Mobile Safari/537.36");
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // 使用 URI 避免二次编码
            java.net.URI uri = java.net.URI.create(urlStr);
            String response = restTemplate.exchange(uri, org.springframework.http.HttpMethod.GET, entity, String.class).getBody();
            JsonNode root = objectMapper.readTree(response);

            List<Map<String, Object>> results = new ArrayList<>();
            JsonNode dataNode = root.path("data").path("info");

            if (dataNode.isArray()) {
                for (JsonNode song : dataNode) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    String hash = song.path("hash").asText("");
                    String albumId = song.path("album_id").asText("");
                    item.put("hash", hash);
                    item.put("albumId", albumId);
                    item.put("name", song.path("songname").asText("未知"));
                    item.put("artist", song.path("singername").asText("未知"));
                    item.put("album", song.path("album_name").asText(""));
                    String duration = song.path("duration").asText("0");
                    item.put("duration", Integer.parseInt(duration));
                    item.put("hash320", song.path("320hash").asText(""));
                    item.put("hash128", song.path("hash").asText(""));
                    item.put("sqhash", song.path("sqhash").asText(""));
                    // 判断是否VIP歌曲
                    int privilege = song.path("privilege").asInt(0);
                    int payType = song.path("pay_type").asInt(0);
                    String songName = song.path("songname").asText("");
                    // Live 版本默认视为 VIP（API 返回的 isVip 不准确）
                    boolean isVip = (privilege == 10) || (payType == 3) || songName.contains("Live");
                    item.put("isVip", isVip);
                    // 音质标识
                    String quality = "免费";
                    if (isVip) {
                        quality = "VIP";
                    } else if (!song.path("320hash").asText("").isEmpty()) {
                        quality = "320k";
                    } else if (!song.path("sqhash").asText("").isEmpty()) {
                        quality = "SQ";
                    }
                    item.put("quality", quality);
                    // 过滤没有音源的歌曲（albumId 为空则无播放源）
                    if (albumId.isEmpty()) {
                        continue;
                    }
                    // 过滤 Live 版本（无法播放）
                    if (songName.contains("Live")) {
                        continue;
                    }
                    results.add(item);
                }
            }

            log.info("音乐搜索 '{}' 共 {} 条结果", keyword, results.size());
            return results;

        } catch (Exception e) {
            log.error("音乐搜索失败: {}", e.getMessage());
            // 备用API
            return searchFallback(keyword, page, pageSize);
        }
    }

    /**
     * 备用搜索 - 使用另一个酷狗接口
     */
    private List<Map<String, Object>> searchFallback(String keyword, int page, int pageSize) {
        try {
            String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
            String urlStr = String.format(
                "https://songsearch.kugou.com/song_search_v2?keyword=%s&page=%d&pagesize=%d&platform=WebFilter",
                encoded, page, pageSize
            );

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            HttpEntity<String> entity = new HttpEntity<>(headers);
            java.net.URI uri = java.net.URI.create(urlStr);
            String response = restTemplate.exchange(uri, org.springframework.http.HttpMethod.GET, entity, String.class).getBody();
            JsonNode root = objectMapper.readTree(response);

            List<Map<String, Object>> results = new ArrayList<>();
            JsonNode listsNode = root.path("data").path("lists");

            if (listsNode.isArray()) {
                for (JsonNode song : listsNode) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    String fileHash = song.path("FileHash").asText("");
                    String albumId = song.path("AlbumID").asText("");
                    item.put("hash", fileHash);
                    item.put("albumId", albumId);
                    item.put("name", song.path("SongName").asText("未知"));
                    item.put("artist", song.path("SingerName").asText("未知"));
                    item.put("album", song.path("AlbumName").asText(""));
                    int duration = song.path("Duration").asInt(0);
                    item.put("duration", duration);
                    item.put("hash320", song.path("FileHash").asText(""));
                    item.put("hash128", song.path("FileHash").asText(""));
                    item.put("sqhash", song.path("HQFileHash").asText(""));
                    // 判断是否VIP歌曲
                    int privilege = song.path("Privilege").asInt(0);
                    int payType = song.path("PayType").asInt(0);
                    String songName = song.path("SongName").asText("");
                    // Live 版本默认视为 VIP（API 返回的 isVip 不准确）
                    boolean isVip = (privilege == 10) || (payType == 3) || songName.contains("Live");
                    item.put("isVip", isVip);
                    String quality = "免费";
                    if (isVip) {
                        quality = "VIP";
                    } else if (!song.path("FileHash").asText("").isEmpty()) {
                        quality = "320k";
                    }
                    item.put("quality", quality);
                    // 过滤没有音源的歌曲（albumId 为空则无播放源）
                    if (albumId.isEmpty()) {
                        continue;
                    }
                    // 过滤 Live 版本（无法播放）
                    if (songName.contains("Live")) {
                        continue;
                    }
                    results.add(item);
                }
            }

            log.info("备用搜索 '{}' 共 {} 条结果", keyword, results.size());
            return results;

        } catch (Exception e2) {
            log.error("备用音乐搜索也失败: {}", e2.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 获取歌曲播放URL
     * @param hash 歌曲hash
     * @param albumId 专辑ID，用于VIP歌曲获取（可选）
     */
    public Map<String, String> getPlayUrl(String hash, String albumId) {
        // 如果有 albumId，先尝试使用 albumId 获取 VIP 播放地址
        if (albumId != null && !albumId.isEmpty()) {
            Map<String, String> result = getPlayUrlWithAlbumId(hash, albumId);
            if (result != null && result.get("url") != null) {
                return result;
            }
        }
        // 否则使用原有逻辑
        return getPlayUrlWithProxy(hash, "320");
    }

    /**
     * 使用 albumId 获取 VIP 播放地址
     */
    private Map<String, String> getPlayUrlWithAlbumId(String hash, String albumId) {
        try {
            // 从酷狗登录服务获取用户ID
            String userIdStr = "866464428";
            try {
                Map<String, Object> loginStatus = kuGouLoginService.getLoginStatus();
                if (loginStatus != null && loginStatus.get("userid") != null) {
                    userIdStr = String.valueOf(loginStatus.get("userid"));
                }
            } catch (Exception e) {
                log.warn("获取酷狗用户ID失败，使用默认: {}", e.getMessage());
            }

            // 使用 www.kugou.com/yy/index.php 接口，传入 album_id
            String url = String.format(
                "https://www.kugou.com/yy/index.php?r=play/getdata&hash=%s&album_id=%s&plat=2&userid=%s&dfid=-&clientver=12569&clienttime=%d&mid=%s&iscorrection=1&privilege=16&appid=1000",
                hash, albumId, userIdStr, System.currentTimeMillis() / 1000, getMid()
            );

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);

            String playUrl = root.path("data").path("play_url").asText("");
            if (playUrl != null && !playUrl.isEmpty() && playUrl.contains("ap")) {
                Map<String, String> result = new LinkedHashMap<>();
                result.put("url", playUrl);
                result.put("name", root.path("data").path("audio_name").asText(""));
                log.info("使用 albumId 获取VIP播放地址成功: {}", albumId);
                return result;
            }

            return null;
        } catch (Exception e) {
            log.error("使用 albumId 获取播放地址失败: {}", e.getMessage());
            return null;
        }
    }

    private String getMid() {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md.digest("-kugou".getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "e10adc3949ba59abbe56e057f20f883e";
        }
    }

    /**
     * 获取歌曲播放URL
     */
    public Map<String, String> getPlayUrl(String hash) {
        return getPlayUrlWithProxy(hash, "320");
    }

    /**
     * 使用指定hash获取播放URL
     */
    public Map<String, String> getPlayUrlWithHash(String hash320, String hash128) {
        // 优先尝试高音质hash
        if (hash320 != null && !hash320.isEmpty()) {
            Map<String, String> result = tryGetPlayUrl(hash320);
            if (result != null) return result;
        }
        if (hash128 != null && !hash128.isEmpty()) {
            Map<String, String> result = tryGetPlayUrl(hash128);
            if (result != null) return result;
        }
        return null;
    }

    /**
     * 尝试获取播放URL
     */
    private Map<String, String> tryGetPlayUrl(String hash) {
        try {
            // 尝试获取128kbps播放链接
            String url = String.format(
                "https://www.kugou.com/yy/index.php?r=play/getdata&hash=%s&plat=0&mid=1",
                hash
            );

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);

            if (root.path("errcode").asInt(0) == 0) {
                String playUrl = root.path("data").path("play_url").asText("");
                String audioName = root.path("data").path("audio_name").asText("");
                if (playUrl != null && !playUrl.isEmpty()) {
                    Map<String, String> result = new LinkedHashMap<>();
                    result.put("url", playUrl);
                    result.put("name", audioName);
                    log.info("成功获取播放地址 (hash: {})", hash.substring(0, 8));
                    return result;
                }
            }

            // 备用方式
            return tryGetPlayUrlFallback(hash);

        } catch (Exception e) {
            log.error("获取播放URL失败 (hash: {}): {}", hash.substring(0, 8), e.getMessage());
            return tryGetPlayUrlFallback(hash);
        }
    }

    /**
     * 备用获取播放URL
     */
    private Map<String, String> tryGetPlayUrlFallback(String hash) {
        try {
            String url = String.format(
                "https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=%s",
                hash
            );

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);

            String playUrl = root.path("url").asText("");
            String songName = root.path("songName").asText("");
            String singerName = root.path("singerName").asText("");

            if (playUrl != null && !playUrl.isEmpty()) {
                Map<String, String> result = new LinkedHashMap<>();
                result.put("url", playUrl);
                result.put("name", singerName + " - " + songName);
                return result;
            }

            return null;

        } catch (Exception e2) {
            log.error("备用获取播放URL也失败: {}", e2.getMessage());
            return null;
        }
    }

    // ==================== 播放地址获取（公网 + 酷狗直连） ====================

    /**
     * 获取播放地址（公网 + 酷狗直连）
     * 不再支持 MoeKoe Music 代理
     */
    public Map<String, String> getPlayUrlWithProxy(String hash, String quality) {
        // 1. 先尝试公网 API（免费歌曲）
        Map<String, String> result = getPlayUrlWithHash(null, hash);
        if (result != null && result.get("url") != null) {
            result.put("source", "public");
            return result;
        }

        // 2. 尝试酷狗直连（VIP 歌曲）
        result = getKugouDirectPlayUrl(hash, quality);
        if (result != null && result.get("url") != null) {
            return result;
        }

        return null;
    }

    // ==================== 酷狗直连 VIP 播放地址 ====================

    /**
     * 酷狗直连获取 VIP 播放地址（使用 v6/priv_url 接口）
     */
    private Map<String, String> getKugouDirectPlayUrl(String hash, String quality) {
        try {
            // 检查是否已登录
            Map<String, Object> loginStatus = kuGouLoginService.getLoginStatus();
            if (loginStatus == null || !Boolean.TRUE.equals(loginStatus.get("loggedIn"))) {
                log.debug("酷狗未登录，跳过直连");
                return null;
            }

            String token = (String) loginStatus.get("token");
            String userid = String.valueOf(loginStatus.get("userid"));
            boolean isVip = Boolean.TRUE.equals(loginStatus.get("isVip"));

            if (token == null || token.isEmpty()) {
                log.debug("无 token，跳过直连");
                return null;
            }

            // 生成签名参数
            long timestamp = System.currentTimeMillis();
            String clienttime = String.valueOf(timestamp / 1000);

            // 生成 key 参数
            String mid = md5("-" + "kugou"); // 使用固定的 dfid
            String key = md5(hash + "185672dd44712f60bb1736df5a377e82" + "1000" + mid + userid);

            // 构建请求体
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("area_code", "1");
            requestBody.put("behavior", "play");

            // 音质列表
            List<String> qualities = new ArrayList<>();
            if ("flac".equals(quality)) {
                qualities.add("flac");
            }
            qualities.add("320");
            qualities.add("128");
            requestBody.put("qualities", qualities);

            // 资源信息
            Map<String, Object> resource = new LinkedHashMap<>();
            resource.put("hash", hash);
            resource.put("type", "audio");
            requestBody.put("resource", resource);

            // tracker_param（包含 VIP token）
            Map<String, Object> trackerParam = new LinkedHashMap<>();
            trackerParam.put("is_free_part", 0);
            trackerParam.put("key", key);
            trackerParam.put("need_climax", 1);
            trackerParam.put("need_xcdn", 1);
            trackerParam.put("pid", "411");
            if (isVip) {
                trackerParam.put("viptoken", token);
            }
            requestBody.put("tracker_param", trackerParam);

            requestBody.put("userid", userid);
            requestBody.put("vip", isVip ? 6 : 0);
            requestBody.put("token", token);

            // 添加客户端信息
            requestBody.put("clienttime", clienttime);
            requestBody.put("clientver", "12569");
            requestBody.put("dfid", "-");
            requestBody.put("mid", mid);
            requestBody.put("appid", 1000);

            String url = "http://tracker.kugou.com/v6/priv_url";

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (Linux; Android 10; Pixel 3) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.120 Mobile Safari/537.36");
            headers.set("Content-Type", "application/json");
            headers.set("Cookie", "dfid=-");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                java.net.URI.create(url),
                HttpMethod.POST,
                entity,
                String.class
            );

            JsonNode root = objectMapper.readTree(response.getBody());

            // 检查是否有播放地址
            JsonNode urlNode = root.path("url");
            if (!urlNode.isMissingNode() && !urlNode.isNull()) {
                String playUrl = urlNode.isArray() ? urlNode.get(0).asText() : urlNode.asText();
                if (playUrl != null && !playUrl.isEmpty()) {
                    Map<String, String> result = new LinkedHashMap<>();
                    result.put("url", playUrl);
                    result.put("bitRate", "320000");
                    result.put("source", "kugou_direct");
                    result.put("isVip", String.valueOf(isVip));
                    log.info("酷狗直连获取成功 (hash: {}, VIP: {})", hash.substring(0, 8), isVip);
                    return result;
                }
            }

            // 检查是否有音质信息
            JsonNode bitrateNode = root.path("bitRate");
            if (!bitrateNode.isMissingNode()) {
                String playUrl = root.path("url").isArray() ? root.path("url").get(0).asText() : root.path("url").asText();
                if (playUrl != null && !playUrl.isEmpty()) {
                    Map<String, String> result = new LinkedHashMap<>();
                    result.put("url", playUrl);
                    result.put("bitRate", String.valueOf(bitrateNode.asInt(0)));
                    result.put("source", "kugou_direct");
                    return result;
                }
            }

            log.warn("酷狗直连未返回有效播放地址 (hash: {})", hash.substring(0, 8));
            return null;

        } catch (Exception e) {
            log.error("酷狗直连获取失败 (hash: {}): {}", hash.substring(0, 8), e.getMessage());
            return null;
        }
    }

    /**
     * MD5 加密工具
     */
    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return "";
        }
    }

}

