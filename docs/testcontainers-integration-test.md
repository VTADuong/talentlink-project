# Hướng dẫn chạy Integration Test với Testcontainers (MySQL thật) — Task `T4E7ABE`

## 1. Kiến trúc kiểm thử tích hợp

Bộ kiểm thử tích hợp trong dự án TalentLink chạy trên **MySQL 8.4 thật** do **Testcontainers 2.x** quản lý vòng đời tự động kết hợp **Spring Boot Testcontainers (`@ServiceConnection`)**:

- **Lớp nền tảng**: `src/test/java/com/talentlink/talentlink/integration/AbstractMySqlTestcontainerBase.java`
  - Khởi chạy container `mysql:8.4` (`org.testcontainers.mysql.MySQLContainer`).
  - Dùng `@ServiceConnection` để tự động ánh xạ `spring.datasource.url`, `username`, `password` vào `DataSource` mà không cần cấu hình thủ công.
  - Dùng profile `application-testcontainers.properties` để bật Flyway migration (`db/migration`) và Hibernate schema trên MySQL thật.
  - Dùng `@Testcontainers(disabledWithoutDocker = true)` để tự động bỏ qua an toàn khi máy local không cài Docker, nhưng chạy đầy đủ khi có Docker hoặc trên GitHub Actions CI.
- **Lớp kiểm thử luồng xuyên suốt**: `src/test/java/com/talentlink/talentlink/integration/MySqlRegistrationToPartnerSearchIntegrationTest.java`

## 2. Các kịch bản kiểm thử trên MySQL thật

| Mã test | Kịch bản kiểm chứng | Xác minh CSDL MySQL & HTTP |
| --- | --- | --- |
| `T4E7ABE-1` | **Đăng ký → Hoàn thiện hồ sơ → Gửi duyệt → Admin duyệt → Đối tác tìm thấy** | 1. Xác minh JDBC kết nối đúng MySQL thật.<br>2. `POST /register` lưu `users` (BCrypt, `STUDENT`) và tự tạo `profiles` (`DRAFT`, `PRIVATE`).<br>3. `POST /me/profile`, `/me/educations`, `/me/skills` (3 kỹ năng), `/me/projects` (đạt 80%); xác minh Đối tác **chưa thấy** ở `/partner/candidates` và bị `404` khi truy cập trực tiếp.<br>4. `POST /me/profile/submit-approval` chuyển `PENDING`, xuất hiện tại `/admin/reviews`; Đối tác vẫn **chưa thấy**.<br>5. `POST /admin/reviews/{id}/approve` chuyển `APPROVED` + `PUBLIC` + `open_to_work = true`, ghi `profile_review_logs` và tạo thông báo `PROFILE_APPROVED`.<br>6. Đối tác lọc `GET /partner/candidates?keyword=...&location=...&skillIds=...&minLevel=4` (chạy SQL `CandidateProfileSpecification` thật trên MySQL) tìm thấy đúng ứng viên; `GET /partner/candidates/{id}` trả `200` và **ẩn tuyệt đối** Email & Số điện thoại. |
| `T4E7ABE-2` | **Từ chối kèm lý do → Ẩn khỏi Đối tác → Sinh viên gửi duyệt lại → Admin duyệt → Đối tác tìm thấy** | Xác minh `POST /admin/reviews/{id}/reject` lưu trạng thái `REJECTED` + lý do, chặn Đối tác (`404`), sau khi sinh viên gửi duyệt lại (`REJECTED → PENDING`) và Admin duyệt (`APPROVED`) thì Đối tác tìm thấy bình thường. |

## 3. Cách chạy kiểm thử

### Chạy trên máy cá nhân (yêu cầu Docker Desktop / OrbStack / Colima đang bật)

```bash
# Chạy riêng Integration Test với Testcontainers MySQL
./mvnw test -Dtest=MySqlRegistrationToPartnerSearchIntegrationTest

# Hoặc chạy toàn bộ Unit Test + MockMvc + Integration Test
./mvnw test
```

### Chạy tự động trên GitHub Actions CI

Workflow `.github/workflows/ci-testcontainers.yml` chạy tự động trên `ubuntu-latest` (có sẵn Docker Engine) mỗi khi push nhánh hoặc mở Pull Request vào `main`, thực thi đầy đủ toàn bộ bộ kiểm thử bao gồm container MySQL 8.4 thật.
