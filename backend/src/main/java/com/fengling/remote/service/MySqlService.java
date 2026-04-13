package com.fengling.remote.service;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;

/**
 * MySQL 远程数据库管理服务
 * 支持动态连接、实时监控、SQL CRUD 操作
 */
@Service
public class MySqlService {

    private static final int MAX_ROWS = 500;

    /**
     * 测试数据库连接
     */
    public Map<String, Object> testConnection(String host, int port, String username, String password, String database) {
        Connection conn = null;
        try {
            String url = buildJdbcUrl(host, port, database);
            conn = DriverManager.getConnection(url, username, password);
            DatabaseMetaData meta = conn.getMetaData();
            return Map.of(
                    "success", true,
                    "message", "连接成功",
                    "database", database,
                    "version", meta.getDatabaseProductVersion(),
                    "driver", meta.getDriverName()
            );
        } catch (Exception e) {
            return Map.of("success", false, "message", "连接失败: " + e.getMessage());
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * 获取所有数据库列表
     */
    public Map<String, Object> getDatabases(String host, int port, String username, String password) {
        Connection conn = null;
        try {
            String url = buildJdbcUrl(host, port, null);
            conn = DriverManager.getConnection(url, username, password);
            DatabaseMetaData meta = conn.getMetaData();
            ResultSet rs = meta.getCatalogs();
            List<String> databases = new ArrayList<>();
            while (rs.next()) {
                databases.add(rs.getString("TABLE_CAT"));
            }
            rs.close();
            return Map.of("success", true, "databases", databases);
        } catch (Exception e) {
            return Map.of("success", false, "message", "获取数据库列表失败: " + e.getMessage(), "databases", List.of());
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * 获取指定数据库的所有表
     */
    public Map<String, Object> getTables(String host, int port, String username, String password, String database) {
        Connection conn = null;
        try {
            String url = buildJdbcUrl(host, port, database);
            conn = DriverManager.getConnection(url, username, password);
            DatabaseMetaData meta = conn.getMetaData();
            ResultSet rs = meta.getTables(database, null, "%", new String[]{"TABLE"});
            List<Map<String, Object>> tables = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> table = new HashMap<>();
                table.put("name", rs.getString("TABLE_NAME"));
                table.put("type", rs.getString("TABLE_TYPE"));
                table.put("comment", rs.getString("REMARKS"));
                tables.add(table);
            }
            rs.close();
            return Map.of("success", true, "tables", tables);
        } catch (Exception e) {
            return Map.of("success", false, "message", "获取表列表失败: " + e.getMessage(), "tables", List.of());
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * 获取表结构
     */
    public Map<String, Object> getTableColumns(String host, int port, String username, String password, String database, String table) {
        Connection conn = null;
        try {
            String url = buildJdbcUrl(host, port, database);
            conn = DriverManager.getConnection(url, username, password);
            DatabaseMetaData meta = conn.getMetaData();

            ResultSet columns = meta.getColumns(database, null, table, "%");
            List<Map<String, Object>> columnList = new ArrayList<>();
            while (columns.next()) {
                Map<String, Object> col = new HashMap<>();
                col.put("name", columns.getString("COLUMN_NAME"));
                col.put("type", columns.getString("TYPE_NAME"));
                col.put("size", columns.getInt("COLUMN_SIZE"));
                col.put("nullable", columns.getInt("NULLABLE") == DatabaseMetaData.columnNullable);
                col.put("defaultValue", columns.getString("COLUMN_DEF"));
                col.put("comment", columns.getString("REMARKS"));
                col.put("position", columns.getInt("ORDINAL_POSITION"));
                columnList.add(col);
            }
            columns.close();

            ResultSet pk = meta.getPrimaryKeys(database, null, table);
            List<String> primaryKeys = new ArrayList<>();
            while (pk.next()) {
                primaryKeys.add(pk.getString("COLUMN_NAME"));
            }
            pk.close();

            return Map.of("success", true, "columns", columnList, "primaryKeys", primaryKeys);
        } catch (Exception e) {
            return Map.of("success", false, "message", "获取表结构失败: " + e.getMessage(), "columns", List.of());
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * 查询表数据（支持分页）
     */
    public Map<String, Object> getTableData(String host, int port, String username, String password,
                                            String database, String table, int page, int pageSize) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            String url = buildJdbcUrl(host, port, database);
            conn = DriverManager.getConnection(url, username, password);

            int offset = (page - 1) * pageSize;

            // 获取总行数
            ps = conn.prepareStatement("SELECT COUNT(*) FROM `" + table + "`");
            rs = ps.executeQuery();
            long total = 0;
            if (rs.next()) total = rs.getLong(1);
            rs.close();
            ps.close();

            // 获取数据
            String sql = "SELECT * FROM `" + table + "` LIMIT " + pageSize + " OFFSET " + offset;
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();

            ResultSetMetaData metaData = rs.getMetaData();
            int colCount = metaData.getColumnCount();
            List<String> headers = new ArrayList<>();
            for (int i = 1; i <= colCount; i++) {
                headers.add(metaData.getColumnLabel(i));
            }

            List<List<Object>> rows = new ArrayList<>();
            int rowCount = 0;
            while (rs.next() && rowCount < MAX_ROWS) {
                List<Object> row = new ArrayList<>();
                for (int i = 1; i <= colCount; i++) {
                    Object val = rs.getObject(i);
                    if (rs.wasNull()) val = "NULL";
                    row.add(val);
                }
                rows.add(row);
                rowCount++;
            }
            rs.close();
            ps.close();

            return Map.of(
                    "success", true,
                    "headers", headers,
                    "rows", rows,
                    "total", total,
                    "page", page,
                    "pageSize", pageSize,
                    "totalPages", (int) Math.ceil((double) total / pageSize)
            );
        } catch (Exception e) {
            return Map.of("success", false, "message", "查询数据失败: " + e.getMessage());
        } finally {
            closeQuietly(rs, ps, conn);
        }
    }

    /**
     * 执行 SQL 语句（CRUD 操作）
     */
    public Map<String, Object> executeSql(String host, int port, String username, String password,
                                          String database, String sql) {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            String url = buildJdbcUrl(host, port, database);
            conn = DriverManager.getConnection(url, username, password);
            stmt = conn.createStatement();

            boolean isQuery = sql.trim().toUpperCase().startsWith("SELECT") || sql.trim().toUpperCase().startsWith("SHOW") || sql.trim().toUpperCase().startsWith("DESCRIBE") || sql.trim().toUpperCase().startsWith("EXPLAIN");

            if (isQuery) {
                rs = stmt.executeQuery(sql);
                ResultSetMetaData metaData = rs.getMetaData();
                int colCount = metaData.getColumnCount();
                List<String> headers = new ArrayList<>();
                for (int i = 1; i <= colCount; i++) {
                    headers.add(metaData.getColumnLabel(i));
                }
                List<List<Object>> rows = new ArrayList<>();
                int rowCount = 0;
                while (rs.next() && rowCount < MAX_ROWS) {
                    List<Object> row = new ArrayList<>();
                    for (int i = 1; i <= colCount; i++) {
                        Object val = rs.getObject(i);
                        if (rs.wasNull()) val = "NULL";
                        row.add(val);
                    }
                    rows.add(row);
                    rowCount++;
                }
                return Map.of(
                        "success", true,
                        "type", "query",
                        "headers", headers,
                        "rows", rows,
                        "rowCount", rowCount,
                        "message", "查询成功，返回 " + rowCount + " 行"
                );
            } else {
                int affected = stmt.executeUpdate(sql);
                return Map.of(
                        "success", true,
                        "type", "update",
                        "affectedRows", affected,
                        "message", "执行成功，影响 " + affected + " 行"
                );
            }
        } catch (Exception e) {
            return Map.of(
                    "success", false,
                    "type", "error",
                    "message", "SQL 执行错误: " + e.getMessage()
            );
        } finally {
            closeQuietly(rs, stmt, conn);
        }
    }

    private String buildJdbcUrl(String host, int port, String database) {
        if (database != null && !database.isEmpty()) {
            return "jdbc:mysql://" + host + ":" + port + "/" + database + "?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
        }
        return "jdbc:mysql://" + host + ":" + port + "?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) try { conn.close(); } catch (Exception ignored) {}
    }

    private void closeQuietly(ResultSet rs, Statement stmt, Connection conn) {
        if (rs != null) try { rs.close(); } catch (Exception ignored) {}
        if (stmt != null) try { stmt.close(); } catch (Exception ignored) {}
        if (conn != null) try { conn.close(); } catch (Exception ignored) {}
    }
}
