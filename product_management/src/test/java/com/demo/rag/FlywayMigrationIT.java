package com.demo.rag;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testcontainers 集成测试：
 * 用真实 MySQL 容器 + Flyway 在“全新数据库”上跑迁移，验证 V1 建表脚本可用。
 *
 * 说明：使用本机已有的 mysql:8.4 镜像；运行前建议设置
 *   TESTCONTAINERS_RYUK_DISABLED=true
 * 避免额外拉取 ryuk 镜像。
 */
@Testcontainers
class FlywayMigrationIT {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("fullstack_demo")
            .withUsername("root")
            .withPassword("test");

    @Test
    void migration_creates_tables_on_fresh_database() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();

        try (Connection conn = DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())) {
            for (String table : new String[]{"category", "product", "sys_user", "product_rag_doc", "flyway_schema_history"}) {
                try (ResultSet rs = conn.getMetaData().getTables(null, null, table, null)) {
                    assertTrue(rs.next(), "迁移后应存在表: " + table);
                }
            }
        }
    }
}
