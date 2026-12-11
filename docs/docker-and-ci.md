# Hướng dẫn Docker Compose & GitHub Actions CI — Task `T4E7ABF`

## 1. Khởi chạy TalentLink App + MySQL 8.4 chỉ bằng 1 lệnh

Tại thư mục gốc dự án, chạy:

```bash
docker compose up --build
```

Sau khi container `mysql` đạt trạng thái `healthy` và `app` khởi động xong:
- Truy cập ứng dụng web tại: **`http://localhost:8080/`**
- Truy cập hộp thư **MailHog Web UI** (xem email OTP quên mật khẩu & thông báo phỏng vấn gửi thật qua SMTP cổng `1025`): **`http://localhost:8025/`**
- Tài khoản mẫu (mật khẩu chung `123456aA@`): `admin@talentlink.demo`, `partner1@talentlink.demo`, `student01@talentlink.demo`.
- Dừng ứng dụng (giữ nguyên dữ liệu DB & uploads):
  ```bash
  docker compose down
  ```
- Dừng và xóa toàn bộ volume dữ liệu để khởi tạo lại từ đầu:
  ```bash
  docker compose down -v
  ```

### Cấu trúc đóng gói Docker
- **`Dockerfile` (Multi-stage)**:
  - Stage `builder` (`maven:3.9.9-eclipse-temurin-17`): Tải dependency và đóng gói executable Spring Boot JAR (`mvn -B package -DskipTests`).
  - Stage `runtime` (`eclipse-temurin:17-jre-jammy`): Ảnh JRE 17 gọn nhẹ, cài `fontconfig` (hỗ trợ xuất CV PDF tiếng Việt) và `curl`, chạy bằng tài khoản không có quyền root (`USER talentlink`), cấu hình `HEALTHCHECK` kiểm tra `http://localhost:8080/login`.
- **`docker-compose.yml`**:
  - Service `mysql` (`mysql:8.4`): Bộ mã `utf8mb4` + `utf8mb4_unicode_ci`, lưu dữ liệu bền vững vào volume `mysql_data`, có `healthcheck` bằng `mysqladmin ping`.
  - Service `app`: Phụ thuộc `mysql` với điều kiện `service_healthy`, kết nối qua mạng nội bộ `talentlink-net`, lưu file ảnh đại diện / chứng chỉ / logo bền vững trong volume `app_uploads`.
- **`.env.docker.example`**: Tập tin mẫu các biến môi trường có thể tùy chỉnh khi cần đổi cổng hoặc mật khẩu.

---

## 2. Pipeline GitHub Actions CI (`.github/workflows/ci.yml`)

Workflow **`TalentLink CI (Build, Test & Docker Compose)`** tự động kích hoạt khi:
- Mở hoặc cập nhật **Pull Request** hướng vào nhánh `main`.
- Đẩy code / merge lên nhánh **`main`** (đảm bảo **CI luôn xanh trên nhánh chính**).
- Kích hoạt thủ công qua nút **Run workflow** (`workflow_dispatch`).

| Job | Môi trường | Công việc thực thi |
| :--- | :--- | :--- |
| **`build-and-test`** | `ubuntu-latest` (JDK 17 Temurin + Docker) | 1. Checkout mã nguồn & cache Maven.<br>2. Chạy toàn bộ bộ kiểm thử tự động (`./mvnw -B test`) bao gồm Unit Test, MockMvc, Security Audit, E2E và **MySQL 8.4 Testcontainers Integration Test**.<br>3. Đóng gói JAR Spring Boot (`./mvnw -B package -DskipTests`).<br>4. Lưu báo cáo kiểm thử (`target/surefire-reports/`) làm artifact. |
| **`docker-compose-smoke`** | `ubuntu-latest` (phụ thuộc `build-and-test`) | 1. Kiểm tra cú pháp `docker compose config -q`.<br>2. Build & khởi chạy toàn bộ stack `docker compose up -d --build`.<br>3. Kiểm tra `http://localhost:8080/login` phản hồi **HTTP 200**.<br>4. Dọn dẹp sạch container & volume (`docker compose down -v`). |
