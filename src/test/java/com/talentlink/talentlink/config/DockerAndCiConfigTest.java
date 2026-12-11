package com.talentlink.talentlink.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Kiểm thử tự động xác thực cấu hình Docker Compose, Dockerfile và GitHub Actions CI (Task T4E7ABF):
 * - docker-compose.yml hợp lệ, chạy đồng thời App + MySQL 8.4 kèm healthcheck & volume bền vững.
 * - Dockerfile dùng multi-stage build (Java 17), chạy user non-root và có HEALTHCHECK.
 * - .github/workflows/ci.yml hợp lệ, kích hoạt build + test khi mở PR và khi đẩy lên nhánh main.
 */
class DockerAndCiConfigTest {

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("T4E7ABF-1: docker-compose.yml hợp lệ, cấu hình đủ service app + mysql kèm healthcheck và depends_on")
    void dockerComposeDefinesAppAndHealthyMysql() throws Exception {
        Path composePath = Path.of("docker-compose.yml");
        assertTrue(Files.exists(composePath), "Phải có file docker-compose.yml ở thư mục gốc dự án");

        Map<String, Object> root = new Yaml().load(Files.readString(composePath));
        assertNotNull(root);

        Map<String, Object> services = (Map<String, Object>) root.get("services");
        assertNotNull(services);
        assertTrue(services.containsKey("mysql"), "docker-compose.yml phải có service mysql");
        assertTrue(services.containsKey("app"), "docker-compose.yml phải có service app");

        Map<String, Object> mysql = (Map<String, Object>) services.get("mysql");
        assertTrue(String.valueOf(mysql.get("image")).startsWith("mysql:8"), "MySQL image phải là phiên bản 8.x");
        assertNotNull(mysql.get("healthcheck"), "Service mysql phải có healthcheck");

        Map<String, Object> app = (Map<String, Object>) services.get("app");
        Map<String, Object> dependsOn = (Map<String, Object>) app.get("depends_on");
        assertNotNull(dependsOn);
        Map<String, Object> mysqlDep = (Map<String, Object>) dependsOn.get("mysql");
        assertEquals("service_healthy", mysqlDep.get("condition"),
                "Service app phải chờ mysql đạt trạng thái service_healthy");

        Map<String, Object> volumes = (Map<String, Object>) root.get("volumes");
        assertNotNull(volumes);
        assertTrue(volumes.containsKey("mysql_data"));
        assertTrue(volumes.containsKey("app_uploads"));
    }

    @Test
    @DisplayName("T4E7ABF-2: Dockerfile multi-stage Java 17, non-root user, có HEALTHCHECK và .dockerignore")
    void dockerfileUsesMultiStageJava17AndNonRootUser() throws Exception {
        Path dockerfilePath = Path.of("Dockerfile");
        assertTrue(Files.exists(dockerfilePath), "Phải có Dockerfile ở thư mục gốc");
        assertTrue(Files.exists(Path.of(".dockerignore")), "Phải có .dockerignore");
        assertTrue(Files.exists(Path.of(".env.docker.example")), "Phải có .env.docker.example");

        String content = Files.readString(dockerfilePath);
        assertTrue(content.contains("AS builder"), "Dockerfile phải dùng multi-stage builder");
        assertTrue(content.contains("AS runtime"), "Dockerfile phải tách stage runtime");
        assertTrue(content.contains("eclipse-temurin:17"), "Dockerfile phải dùng Java 17");
        assertTrue(content.contains("USER talentlink"), "Runtime container phải chạy non-root user");
        assertTrue(content.contains("HEALTHCHECK"), "Dockerfile phải có HEALTHCHECK");
        assertTrue(content.contains("EXPOSE 8080"), "Dockerfile phải expose cổng 8080");
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("T4E7ABF-3: GitHub Actions CI (.github/workflows/ci.yml) chạy build + test trên PR và nhánh main")
    void githubActionsCiRunsBuildTestAndDockerSmokeOnPrAndMain() throws Exception {
        Path ciPath = Path.of(".github/workflows/ci.yml");
        assertTrue(Files.exists(ciPath), "Phải có workflow .github/workflows/ci.yml");

        String rawYaml = Files.readString(ciPath);
        Map<String, Object> root = new Yaml().load(rawYaml);
        assertNotNull(root);

        // SnakeYAML 1.1 parse key "on" thành Boolean.TRUE
        Object onBlock = root.containsKey("on") ? root.get("on") : root.get(Boolean.TRUE);
        assertNotNull(onBlock, "Workflow phải định nghĩa trigger on");
        Map<String, Object> triggers = (Map<String, Object>) onBlock;
        assertTrue(triggers.containsKey("push"), "CI phải chạy khi push lên main");
        assertTrue(triggers.containsKey("pull_request"), "CI phải chạy khi mở Pull Request");

        Map<String, Object> push = (Map<String, Object>) triggers.get("push");
        Map<String, Object> pr = (Map<String, Object>) triggers.get("pull_request");
        assertTrue(((List<?>) push.get("branches")).contains("main"));
        assertTrue(((List<?>) pr.get("branches")).contains("main"));

        Map<String, Object> jobs = (Map<String, Object>) root.get("jobs");
        assertNotNull(jobs);
        assertTrue(jobs.containsKey("build-and-test"), "CI phải có job build-and-test");
        assertTrue(jobs.containsKey("docker-compose-smoke"), "CI phải có job docker-compose-smoke");
        assertTrue(rawYaml.contains("./mvnw -B test"), "CI phải chạy kiểm thử Maven");
        assertTrue(rawYaml.contains("./mvnw -B package -DskipTests"), "CI phải build gói JAR");
        assertTrue(rawYaml.contains("docker compose up -d --build"), "CI phải kiểm thử khởi chạy Docker Compose");
    }
}
