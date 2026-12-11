package com.talentlink.talentlink.integration;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/**
 * Lớp nền tảng dùng chung cho các Integration Test chạy trên MySQL thật bằng Testcontainers (Task T4E7ABE):
 * - Khởi chạy container MySQL 8.4 thật qua Testcontainers 2.x.
 * - Dùng {@link ServiceConnection} của Spring Boot để tự động nạp URL/username/password vào DataSource.
 * - {@code disabledWithoutDocker = true} giúp tự bỏ qua an toàn khi máy local không cài Docker,
 *   nhưng chạy đầy đủ trên máy có Docker Desktop / OrbStack / GitHub Actions CI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("testcontainers")
@Tag("integration")
@Testcontainers(disabledWithoutDocker = true)
public abstract class AbstractMySqlTestcontainerBase {

    @Container
    @ServiceConnection
    static final MySQLContainer MYSQL_CONTAINER = new MySQLContainer("mysql:8.4")
            .withDatabaseName("talentlink_it_db")
            .withUsername("talentlink_it")
            .withPassword("talentlink_it_pass");
}
