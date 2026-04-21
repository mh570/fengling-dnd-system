package com.fengling.remote.controller;

import com.fengling.remote.service.MySqlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * MySQL 远程数据库管理控制器
 * 支持连接管理、实时监控、SQL CRUD 操作
 * 
 * 安全加固：SQL 白名单验证，只允许 SELECT/SHOW/DESCRIBE/EXPLAIN 操作
 */
@RestController
@RequestMapping("/api/mysql")
public class MySqlController {

    @Autowired
    private MySqlService mySqlService;

    /** 允许的 SQL 操作类型（白名单） */
    private static final Set<String> ALLOWED_SQL_PREFIXES = Set.of(
        "SELECT", "SHOW", "DESCRIBE", "DESC", "EXPLAIN"
    );
    
    /** 禁止的关键词（黑名单） */
    private static final Set<String> BLOCKED_KEYWORDS = Set.of(
        "INSERT", "UPDATE", "DELETE", "DROP", "TRUNCATE", "ALTER", 
        "CREATE", "GRANT", "REVOKE", "LOAD", "OUTFILE", "INFILE",
        ";", "--", "/*", "*/", "XP_", "EXEC", "EXECUTE"
    );
    
    /** SQL 复杂度限制：最大子查询层数 */
    private static final int MAX_SUBQUERY_DEPTH = 2;
    
    /** SQL 最大长度限制 */
    private static final int MAX_SQL_LENGTH = 2000;

    /**
     * 测试 MySQL 连接
     */
    @PostMapping("/connect")
    public ResponseEntity<?> connect(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        return ResponseEntity.ok(mySqlService.testConnection(host, port, username, password, database));
    }

    /**
     * 获取所有数据库
     */
    @PostMapping("/databases")
    public ResponseEntity<?> getDatabases(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        return ResponseEntity.ok(mySqlService.getDatabases(host, port, username, password));
    }

    /**
     * 获取所有表
     */
    @PostMapping("/tables")
    public ResponseEntity<?> getTables(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        return ResponseEntity.ok(mySqlService.getTables(host, port, username, password, database));
    }

    /**
     * 获取表结构
     */
    @PostMapping("/columns")
    public ResponseEntity<?> getColumns(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        String table = (String) body.get("table");
        return ResponseEntity.ok(mySqlService.getTableColumns(host, port, username, password, database, table));
    }

    /**
     * 查询表数据（分页）
     */
    @PostMapping("/data")
    public ResponseEntity<?> getData(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        String table = (String) body.get("table");
        int page = body.containsKey("page") ? ((Number) body.get("page")).intValue() : 1;
        int pageSize = body.containsKey("pageSize") ? ((Number) body.get("pageSize")).intValue() : 50;
        return ResponseEntity.ok(mySqlService.getTableData(host, port, username, password, database, table, page, pageSize));
    }

    /**
     * 执行自定义 SQL（仅限安全操作）
     * 允许: SELECT, SHOW, DESCRIBE, EXPLAIN
     * 禁止: INSERT, UPDATE, DELETE, DROP, TRUNCATE 等
     */
    @PostMapping("/execute")
    public ResponseEntity<?> executeSql(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        String sql = (String) body.get("sql");
        
        // 空值校验
        if (sql == null || sql.trim().isEmpty()) {
            return ResponseEntity.ok(Map.of("success", false, "message", "SQL 不能为空"));
        }
        
        // 长度校验
        if (sql.length() > MAX_SQL_LENGTH) {
            return ResponseEntity.ok(Map.of("success", false, "message", 
                "SQL 过长，最多允许 " + MAX_SQL_LENGTH + " 字符"));
        }
        
        // SQL 安全验证
        String validationResult = validateSql(sql);
        if (validationResult != null) {
            return ResponseEntity.ok(Map.of("success", false, "message", validationResult));
        }
        
        return ResponseEntity.ok(mySqlService.executeSql(host, port, username, password, database, sql));
    }
    
    /**
     * SQL 安全验证
     * @param sql 原始 SQL 语句
     * @return null 表示验证通过，String 表示错误消息
     */
    private String validateSql(String sql) {
        String upperSql = sql.trim().toUpperCase();
        
        // 1. 检查是否以允许的前缀开头
        boolean hasAllowedPrefix = ALLOWED_SQL_PREFIXES.stream()
            .anyMatch(prefix -> upperSql.startsWith(prefix));
        if (!hasAllowedPrefix) {
            return "只允许 SELECT/SHOW/DESCRIBE/EXPLAIN 操作";
        }
        
        // 2. 检查黑名单关键词
        for (String keyword : BLOCKED_KEYWORDS) {
            // 对于符号关键词，需要完整匹配
            if (keyword.length() <= 2) {
                if (upperSql.contains(keyword)) {
                    return "禁止使用 " + keyword + " 关键字";
                }
            } else {
                // 对于单词关键词，检查是否是独立单词
                Pattern pattern = Pattern.compile("\\b" + keyword + "\\b", Pattern.CASE_INSENSITIVE);
                if (pattern.matcher(sql).find()) {
                    return "禁止使用 " + keyword + " 操作";
                }
            }
        }
        
        // 3. 检查子查询深度
        int depth = countSubqueryDepth(sql);
        if (depth > MAX_SUBQUERY_DEPTH) {
            return "子查询层数过多，最多允许 " + MAX_SUBQUERY_DEPTH + " 层";
        }
        
        // 4. 检查 UNION 次数
        int unionCount = countOccurrences(upperSql, "UNION");
        if (unionCount > 5) {
            return "UNION 操作过多，最多允许 5 次";
        }
        
        // 5. 检查是否有多个语句（分号）
        int semicolonCount = countOccurrences(sql, ";");
        if (semicolonCount > 1) {
            return "禁止多条 SQL 语句";
        }
        
        return null; // 验证通过
    }
    
    /**
     * 计算子查询深度
     */
    private int countSubqueryDepth(String sql) {
        int depth = 0;
        int maxDepth = 0;
        boolean inString = false;
        int parenCount = 0;
        
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            
            // 处理字符串字面量
            if (c == '\'' && (i == 0 || sql.charAt(i - 1) != '\\')) {
                inString = !inString;
                continue;
            }
            if (inString) continue;
            
            if (c == '(') {
                parenCount++;
                // 检查前一个词是否是 SELECT
                int j = i - 1;
                while (j >= 0 && Character.isWhitespace(sql.charAt(j))) j--;
                if (j >= 6) {
                    String word = sql.substring(Math.max(0, j - 6), j + 1).trim().toUpperCase();
                    if ("SELECT".equals(word)) {
                        depth++;
                        maxDepth = Math.max(maxDepth, depth);
                    }
                }
            } else if (c == ')') {
                parenCount--;
                if (parenCount < 0) parenCount = 0;
                if (parenCount == 0 && depth > 0) {
                    depth--;
                }
            }
        }
        
        return maxDepth;
    }
    
    /**
     * 统计关键词出现次数
     */
    private int countOccurrences(String str, String keyword) {
        int count = 0;
        int idx = 0;
        while ((idx = str.indexOf(keyword, idx)) != -1) {
            count++;
            idx += keyword.length();
        }
        return count;
    }
}
