# ==============================================================================
# Multi-stage Dockerfile cho TalentLink (Spring Boot 4.2 + Java 17)
# Task T4E7ABF: Đóng gói nhẹ, chạy không quyền root, hỗ trợ font tiếng Việt PDF
# ==============================================================================

# --- Stage 1: Build executable JAR với Maven Wrapper ---
FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src/ src/
RUN ./mvnw -B package -DskipTests

# --- Stage 2: Runtime image gọn nhẹ với JRE 17 ---
FROM eclipse-temurin:17-jre-jammy AS runtime

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl fontconfig \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system talentlink && useradd --system --gid talentlink talentlink

WORKDIR /app

COPY --from=builder /workspace/target/talentlink-*.jar /app/app.jar

RUN mkdir -p /app/uploads/avatars /app/uploads/certificates /app/uploads/company-logos \
    && chown -R talentlink:talentlink /app

USER talentlink

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=45s --retries=5 \
    CMD curl -fsS http://localhost:8080/login >/dev/null || exit 1

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-jar", "/app/app.jar"]
