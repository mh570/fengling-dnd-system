package com.fengling.remote.controller;

import com.fengling.remote.service.MySqlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * MySQL 远程数据库管理控制器
 * 支持连接管理、实时监控、SQL CRUD 操作
 */
@RestController
@RequestMapping("/api/mysql")
public class MySqlController {

    @Autowired
    private MySqlService mySqlService;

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
     * 执行自定义 SQL
     */
    @PostMapping("/execute")
    public ResponseEntity<?> executeSql(@RequestBody Map<String, Object> body) {
        String host = (String) body.getOrDefault("host", "localhost");
        int port = body.containsKey("port") ? ((Number) body.get("port")).intValue() : 3306;
        String username = (String) body.getOrDefault("username", "root");
        String password = (String) body.getOrDefault("password", "");
        String database = (String) body.get("database");
        String sql = (String) body.get("sql");
        if (sql == null || sql.trim().isEmpty()) {
            return ResponseEntity.ok(Map.of("success", false, "message", "SQL 不能为空"));
        }
        return ResponseEntity.ok(mySqlService.executeSql(host, port, username, password, database, sql));
    }
}
