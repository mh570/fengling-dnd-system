package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.KugouUser;
import com.fengling.remote.repository.KuGouUserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 酷狗登录服务 - 使用手机号+验证码登录
 * 支持VIP歌曲播放，Token持久化到数据库和Redis
 */
@Slf4j
@Service
public class KuGouLoginService {

    private final RestTemplate restTemplate;
    private final KuGouUserRepository userRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 登录信息缓存（内存）
    private final Map<String, Object> loginCache = new ConcurrentHashMap<>();
    private long loginExpireTime = 0;
    private static final long LOGIN_VALID_DURATION = 30 * 24 * 60 * 60 * 1000L; // 30天

    // Redis key
    private static final String REDIS_KEY = "kugou:login:token";
    private static final String REDIS_EXPIRE_KEY = "kugou:login:expire";

    // 酷狗API基础URL
    private static final String KUGOU_API_BASE = "http://127.0.0.1:3000";

    public KuGouLoginService(RestTemplate restTemplate, KuGouUserRepository userRepository, 
                          RedisTemplate<String, Object> redisTemplate) {
        this.restTemplate = restTemplate;
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
        // 启动时从数据库或Redis加载
        loadTokenFromStorage();
    }

    /**
     * 从数据库或Redis加载Token
     */
    private void loadTokenFromStorage() {
        // 1. 尝试从Redis加载
        try {
            Map<Object, Object> redisData = redisTemplate.opsForHash().entries(REDIS_KEY);
            if (!redisData.isEmpty()) {
                for (Map.Entry<Object, Object> entry : redisData.entrySet()) {
                    loginCache.put(entry.getKey().toString(), entry.getValue());
                }
                Object expireObj = redisTemplate.opsForValue().get(REDIS_EXPIRE_KEY);
                if (expireObj != null) {
                    loginExpireTime = Long.parseLong(expireObj.toString());
                }
                log.info("已从Redis加载Token: userId={}", loginCache.get("userid"));
                return;
            }
        } catch (Exception e) {
            log.warn("Redis加载失败: {}", e.getMessage());
        }

        // 2. 尝试从数据库加载
        try {
            userRepository.findFirstByStatus("active").ifPresent(user -> {
                loginCache.put("userid", user.getUserId());
                loginCache.put("username", user.getUsername());
                loginCache.put("token", user.getToken());
                loginCache.put("nickname", user.getNickname());
                loginCache.put("isVip", user.getIsVip());
                loginCache.put("vip_type", user.getIsVip() ? 6 : 0);
                if (user.getVipExpireTime() != null) {
                    loginCache.put("vip_end_time", user.getVipExpireTime().toString());
                }
                if (user.getCookie() != null) {
                    loginCache.put("cookie", user.getCookie());
                }
                loginExpireTime = System.currentTimeMillis() + LOGIN_VALID_DURATION;
                log.info("已从数据库加载Token: userId={}", user.getUserId());
                
                // 同步到Redis
                saveToRedis();
            });
        } catch (Exception e) {
            log.warn("数据库加载失败: {}", e.getMessage());
        }
    }

    /**
     * 保存到Redis
     */
    private void saveToRedis() {
        try {
            Map<String, String> data = new LinkedHashMap<>();
            loginCache.forEach((k, v) -> data.put(k, String.valueOf(v)));
            redisTemplate.opsForHash().putAll(REDIS_KEY, data);
            redisTemplate.opsForValue().set(REDIS_EXPIRE_KEY, String.valueOf(loginExpireTime), 30, TimeUnit.DAYS);
        } catch (Exception e) {
            log.warn("保存到Redis失败: {}", e.getMessage());
        }
    }

    /**
     * 保存到数据库
     */
    private void saveToDatabase() {
        try {
            String userId = loginCache.get("userid") != null ? loginCache.get("userid").toString() : null;
            if (userId == null) return;

            KugouUser user = userRepository.findByUsername(loginCache.get("username").toString())
                    .orElse(new KugouUser());
            user.setUserId(userId);
            user.setUsername(loginCache.get("username").toString());
            user.setToken(loginCache.get("token") != null ? loginCache.get("token").toString() : null);
            user.setNickname(loginCache.get("nickname") != null ? loginCache.get("nickname").toString() : null);
            user.setIsVip(Boolean.TRUE.equals(loginCache.get("isVip")));
            user.setVipExpireTime(loginCache.get("vip_end_time") != null ? 
                    LocalDateTime.parse(loginCache.get("vip_end_time").toString()) : null);
            user.setCookie(loginCache.get("cookie") != null ? loginCache.get("cookie").toString() : null);
            user.setStatus("active");
            userRepository.save(user);
            log.info("已保存到数据库: userId={}", userId);
        } catch (Exception e) {
            log.warn("保存到数据库失败: {}", e.getMessage());
        }
    }

    /**
     * 发送手机验证码
     */
    public Map<String, Object> sendVerifyCode(String mobile) {
        try {
            String url = KUGOU_API_BASE + "/captcha/sent?mobile=" + mobile;
            String response = restTemplate.getForObject(url, String.class);
            log.info("发送验证码响应: {}", response);
            
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "验证码已发送");
            return result;
        } catch (Exception e) {
            log.error("发送验证码失败: {}", e.getMessage());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", false);
            result.put("message", "发送失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 手机号验证码登录
     */
    public Map<String, Object> loginWithCode(String mobile, String code) {
        try {
            String url = KUGOU_API_BASE + "/login/cellphone?mobile=" + mobile + "&code=" + code;
            String response = restTemplate.getForObject(url, String.class);
            log.info("登录响应: {}", response);
            
            // 解析响应
            Map<String, Object> result = parseLoginResponse(response);
            if (Boolean.TRUE.equals(result.get("loggedIn"))) {
                // 保存登录信息
                loginCache.clear();
                loginCache.putAll(result);
                loginExpireTime = System.currentTimeMillis() + LOGIN_VALID_DURATION;
                log.info("酷狗登录成功: 用户ID={}, VIP类型={}", result.get("userid"), result.get("vipType"));
                
                // 持久化到数据库和Redis
                saveToRedis();
                saveToDatabase();
            }
            return result;
        } catch (Exception e) {
            log.error("登录失败: {}", e.getMessage());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("loggedIn", false);
            result.put("message", "登录失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 解析登录响应
     * 支持 JSON 格式: {"status":1, "data":{...}} 或 cookie 格式: userid=xxx;token=xxx;t1=xxx
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseLoginResponse(String response) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        if (response == null || response.isEmpty()) {
            result.put("loggedIn", false);
            result.put("message", "响应为空");
            return result;
        }
        
        // 检查是否是 JSON 格式
        if (response.trim().startsWith("{")) {
            try {
                Map<String, Object> json = objectMapper.readValue(response, Map.class);
                
                // 检查 status 字段
                Object statusObj = json.get("status");
                if (statusObj == null || (statusObj instanceof Number && ((Number) statusObj).intValue() != 1)) {
                    result.put("loggedIn", false);
                    result.put("message", "登录失败: status=" + statusObj);
                    return result;
                }
                
                // 获取 data 部分
                Object dataObj = json.get("data");
                if (dataObj == null || !(dataObj instanceof Map)) {
                    result.put("loggedIn", false);
                    result.put("message", "登录失败: 无data");
                    return result;
                }
                
                Map<String, Object> data = (Map<String, Object>) dataObj;
                
                // 提取关键信息
                Long userid = data.get("userid") instanceof Number ? ((Number) data.get("userid")).longValue() : null;
                String token = (String) data.get("token");
                String t1 = (String) data.get("t1");
                String nickname = (String) data.get("nickname");
                Integer isVip = data.get("is_vip") instanceof Number ? ((Number) data.get("is_vip")).intValue() : 0;
                String vipEndTime = (String) data.get("vip_end_time");
                String mEndTime = (String) data.get("m_end_time");
                String pic = (String) data.get("pic");
                
                if (userid == null || token == null) {
                    result.put("loggedIn", false);
                    result.put("message", "解析失败: 缺少userid或token");
                    return result;
                }
                
                // 构建 cookie 字符串
                String cookie = "userid=" + userid + ";token=" + token;
                if (t1 != null && !t1.isEmpty()) {
                    cookie += ";t1=" + t1;
                }
                
                result.put("loggedIn", true);
                result.put("userid", userid);
                result.put("token", token);
                result.put("cookie", cookie);
                result.put("nickname", nickname != null ? nickname : "");
                result.put("isVip", isVip);
                result.put("vipEndTime", vipEndTime != null ? vipEndTime : "");
                result.put("mEndTime", mEndTime != null ? mEndTime : "");
                result.put("pic", pic != null ? pic : "");
                result.put("message", "登录成功");
                
                return result;
            } catch (Exception e) {
                log.error("JSON解析失败: {}", e.getMessage());
                result.put("loggedIn", false);
                result.put("message", "解析失败: " + e.getMessage());
                return result;
            }
        }
        
        // 解析 cookie 格式: userid=xxx;token=xxx;t1=xxx
        String[] pairs = response.split(";");
        String userid = "";
        String token = "";
        String t1 = "";
        
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                String key = kv[0].trim();
                String value = kv[1].trim();
                if ("userid".equals(key)) {
                    userid = value;
                } else if ("token".equals(key)) {
                    token = value;
                } else if ("t1".equals(key)) {
                    t1 = value;
                }
            }
        }
        
        if (userid.isEmpty()) {
            result.put("loggedIn", false);
            result.put("message", "解析失败: " + response);
            return result;
        }
        
        // 构建 cookie 字符串
        String cookie = "userid=" + userid + ";token=" + token;
        if (!t1.isEmpty()) {
            cookie += ";t1=" + t1;
        }
        
        result.put("loggedIn", true);
        result.put("userid", Long.parseLong(userid));
        result.put("token", token);
        result.put("cookie", cookie);
        result.put("message", "登录成功");
        
        return result;
    }

    /**
     * 获取登录状态
     */
    public Map<String, Object> getLoginStatus() {
        Map<String, Object> result = new LinkedHashMap<>();
        
        if (loginCache.isEmpty()) {
            result.put("loggedIn", false);
            result.put("message", "未登录");
            return result;
        }
        
        if (System.currentTimeMillis() > loginExpireTime) {
            loginCache.clear();
            result.put("loggedIn", false);
            result.put("message", "登录已过期");
            return result;
        }
        
        result.putAll(loginCache);
        result.put("loggedIn", true);
        return result;
    }

    /**
     * 检查是否已登录
     */
    public boolean isLoggedIn() {
        Map<String, Object> status = getLoginStatus();
        return Boolean.TRUE.equals(status.get("loggedIn"));
    }

    /**
     * 退出登录
     */
    public void logout() {
        loginCache.clear();
        loginExpireTime = 0;
        log.info("已退出酷狗登录");
    }
}