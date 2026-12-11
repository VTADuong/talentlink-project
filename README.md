# TalentLink — Nền tảng Kết nối Sinh viên & Doanh nghiệp Tuyển dụng

[![TalentLink CI](https://github.com/VTADuong/talentlink-project/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/VTADuong/talentlink-project/actions/workflows/ci.yml)

**TalentLink** là hệ thống web kết nối **Sinh viên (Ứng viên)** với **Đối tác tuyển dụng (Doanh nghiệp)** dưới sự kiểm duyệt và điều phối minh bạch của **Quản trị viên**, xây dựng bằng **Spring Boot 4 (Java 17)**, **Thymeleaf**, **Spring Security 6**, **Spring Data JPA**, **MySQL** và **Flyway Migration**.

---

## 1. Tính năng nổi bật theo 3 vai trò

| Vai trò | Các chức năng chính đã hoàn thiện |
| :--- | :--- |
| **Sinh viên (`STUDENT`)** | Đăng ký tự tạo hồ sơ riêng tư, cập nhật hồ sơ cơ bản, tải ảnh đại diện (JPG/PNG ≤ 2MB, xem trước, xóa ảnh cũ), quản lý Học vấn / Kỹ năng theo nhóm (mức 1–5) / Dự án cá nhân (tối đa 20) / Chứng chỉ kèm file minh chứng (PDF/JPG/PNG ≤ 5MB), xem thanh tiến độ % hoàn thiện, Xem trước hồ sơ ẩn Email/SĐT (1 truy vấn gộp không N+1), gửi duyệt Công khai / rút về Riêng tư, xem lượt Đối tác đã xem hồ sơ, nhận & phản hồi lời mời phỏng vấn (chấp nhận chốt lịch hẹn hoặc từ chối có lý do), Trung tâm Thông báo. |
| **Đối tác (`PARTNER`)** | Quản lý thông tin & logo công ty (`/partner/company`), Tìm kiếm ứng viên Công khai (`/partner/candidates` — JPA Specification lọc nhiều kỹ năng kèm mức tối thiểu, từ khóa, địa điểm, sắp xếp, phân trang, giữ nguyên bộ lọc trên URL GET), xem chi tiết hồ sơ công khai ẩn Email/SĐT (hồ sơ chưa công khai trả `404`), lưu Shortlist kèm ghi chú riêng không trùng lặp (`/partner/shortlist`), gửi & theo dõi Yêu cầu phỏng vấn (`/partner/interviews`), nhận thông báo chuông khi sinh viên phản hồi. |
| **Quản trị viên (`ADMIN`)** | **Dashboard thống kê Chart.js (`/admin`)** với 4 truy vấn gộp `GROUP BY` (hồ sơ theo trạng thái, top 10 kỹ năng phổ biến, yêu cầu phỏng vấn theo trạng thái, đăng ký mới 30 ngày gần nhất), quản trị tài khoản (`/admin/users` — khóa/mở khóa, đặt lại mật khẩu), quản trị danh mục kỹ năng (`/admin/skills`), hàng chờ duyệt hồ sơ phân trang kèm lịch sử duyệt (`/admin/reviews`), điều phối & xử lý yêu cầu phỏng vấn (`/admin/interviews` — chuyển cho sinh viên hoặc hủy khi cần). |

---

## 2. Công nghệ sử dụng & Kiến trúc

- **Ngôn ngữ:** Java 17 (LTS)
- **Framework:** Spring Boot 4.2.0 (Web MVC, Thymeleaf, Spring Security 6, Spring Data JPA, Bean Validation)
- **Cơ sở dữ liệu:** MySQL 8.0+ & Flyway Migration (`src/main/resources/db/migration`)
- **Giao diện:** Bootstrap 5.3, Bootstrap Icons, Chart.js 4, Responsive 375px & 1366px
- **Kiểm thử:** JUnit 5, Mockito, Spring MockMvc, Testcontainers MySQL 8.4 (**136+ bài kiểm thử tự động + Integration Test MySQL thật**)
- **Đóng gói & CI/CD:** Multi-stage `Dockerfile`, `docker-compose.yml` (App + MySQL 8.4 bằng 1 lệnh), GitHub Actions CI (`.github/workflows/ci.yml`)

```text
src/
├── main/
│   ├── java/com/talentlink/talentlink/
│   │   ├── config/          # SecurityConfig, Success/Failure Handlers, seed dữ liệu mẫu
│   │   ├── controller/      # MVC Controllers (Auth, Me, Partner, Admin, Notifications, File, Error)
│   │   ├── dto/             # DTOs & Bean Validation (@NotBlank, @Email, @Pattern, @Size)
│   │   ├── entity/          # JPA Entities (User, Profile, Education, Skill, Project, Certificate, Company, ShortlistItem, InterviewRequest, Notification, ...)
│   │   ├── exception/       # BusinessException, ForbiddenOperationException, ResourceNotFoundException
│   │   ├── repository/      # Spring Data JPA Repositories, Specification & truy vấn gộp GROUP BY
│   │   └── service/         # Business Logic, State Machines & kiểm tra Magic Bytes upload
│   └── resources/
│       ├── db/migration/    # Flyway SQL migrations (V1__init.sql)
│       ├── static/css/      # style.css (Responsive 375px & 1366px)
│       ├── templates/       # Giao diện Thymeleaf tiếng Việt có dấu (100% th:text chống XSS)
│       ├── application.properties
│       └── application-dev.properties
└── test/                    # 19 class test (Unit Test + MockMvc + Security Audit + Sprint 2 Suite)
```

---

## 3. Yêu cầu cài đặt & Cách chạy dự án

### Yêu cầu môi trường
- **JDK 17+** (khuyến nghị Microsoft OpenJDK 17 / Temurin 17)
- **MySQL 8.0+** đang chạy tại local (cổng mặc định `3306`)
- **Git** (hoặc **GitHub Desktop**) & trình duyệt web hiện đại (Chrome / Edge / Safari)

### Bước 1: Clone mã nguồn
```bash
git clone https://github.com/VTADuong/talentlink-project.git
cd talentlink-project
```

### Bước 2: Thiết lập biến môi trường (Profile `dev`)
Dự án kích hoạt mặc định profile `dev` ([application-dev.properties](src/main/resources/application-dev.properties)) và tự tạo database `talentlink_db` nếu chưa tồn tại (`createDatabaseIfNotExist=true`):

| Biến môi trường | Mô tả | Giá trị mặc định |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Profile Spring Boot | `dev` |
| `SERVER_PORT` | Cổng chạy ứng dụng | `8080` |
| `DB_HOST` | Host MySQL | `localhost` |
| `DB_PORT` | Cổng MySQL | `3306` |
| `DB_NAME` | Tên cơ sở dữ liệu | `talentlink_db` |
| `DB_USERNAME` | Tên đăng nhập MySQL | `root` |
| `DB_PASSWORD` | Mật khẩu MySQL | *(trống)* |

**macOS / Linux:**
```bash
export DB_USERNAME=root
export DB_PASSWORD=mat_khau_mysql_cua_ban
export DB_NAME=talentlink_db
```

**Windows (PowerShell):**
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="mat_khau_mysql_cua_ban"
$env:DB_NAME="talentlink_db"
```

### Bước 3: Khởi chạy ứng dụng
```bash
./mvnw spring-boot:run
```
- Mở trình duyệt tại: **`http://localhost:8080/`**
- Khi bảng `users` / `skills` còn trống, ứng dụng tự động khởi tạo sẵn bộ **tài khoản mẫu**, **2 hồ sơ mẫu**, **10 kỹ năng chuẩn** để demo ngay lập tức.

### Bước 4: Chạy bộ kiểm thử tự động
```bash
./mvnw test
```

### Chạy nhanh App + MySQL bằng Docker Compose (chỉ 1 lệnh)
Nếu máy đã cài **Docker Desktop** (hoặc **Docker Engine + Compose v2**), chỉ cần chạy duy nhất 1 lệnh tại thư mục gốc dự án:
```bash
docker compose up --build
```
- Docker Compose sẽ tự động khởi chạy **MySQL 8.4** (UTF-8 `utf8mb4`), chờ database sẵn sàng (`service_healthy`), build **TalentLink App (Java 17)** và mở tại **`http://localhost:8080/`**.
- Dừng ứng dụng và xóa dữ liệu volume:
```bash
docker compose down -v
```

### Tích hợp liên tục (GitHub Actions CI)
- Workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) tự động chạy khi mở **Pull Request** hoặc đẩy mã lên **`main`**:
  1. **`build-and-test`**: Build bằng JDK 17, chạy toàn bộ Unit Test + MockMvc + Integration Test Testcontainers trên MySQL 8.4 thật, đóng gói JAR và lưu Surefire Reports.
  2. **`docker-compose-smoke`**: Kiểm tra cú pháp `docker-compose.yml`, build & khởi chạy `docker compose up -d --build`, xác minh ứng dụng phản hồi HTTP `200` tại `/login` rồi dọn dẹp container.

---

## 4. Tài khoản mẫu cho từng vai trò

> Mật khẩu mặc định cho tất cả tài khoản mẫu: **`123456aA@`** (đã mã hóa BCrypt trong CSDL).

| Vai trò | Email đăng nhập | Mật khẩu | Trang chủ sau đăng nhập | Ghi chú sử dụng |
| :--- | :--- | :--- | :--- | :--- |
| **Quản trị viên (`ADMIN`)** | `admin@talentlink.demo` | `123456aA@` | `/admin/dashboard` (`/admin`) | Dashboard Chart.js, duyệt hồ sơ, điều phối phỏng vấn, quản trị user/kỹ năng |
| **Đối tác (`PARTNER`)** | `partner1@talentlink.demo` | `123456aA@` | `/partner/dashboard` | Tìm ứng viên, Shortlist, gửi yêu cầu phỏng vấn, sửa thông tin công ty |
| **Sinh viên 01 (`STUDENT`)** | `student01@talentlink.demo` | `123456aA@` | `/me/dashboard` | Hồ sơ có sẵn Học vấn & 3 Kỹ năng (Java, Spring Boot, MySQL) |
| **Sinh viên 02 (`STUDENT`)** | `student02@talentlink.demo` | `123456aA@` | `/me/dashboard` | Dùng để kiểm thử cô lập dữ liệu & chặn IDOR (`403 Forbidden`) |
| **Tài khoản bị khóa** | `locked@talentlink.demo` | `123456aA@` | *(Bị chặn đăng nhập)* | Kiểm thử báo rõ lý do tài khoản bị khóa khi đăng nhập |

---

## 5. Ảnh chụp các màn hình chính

### 5.1. Trang chủ & Đăng nhập phân quyền 3 vai trò (`/login`)
![Trang đăng nhập TalentLink](docs/screenshots/01-login-and-home.svg)

### 5.2. Hồ sơ Sinh viên, Mức hoàn thiện % & Trạng thái duyệt (`/me/profile`)
![Hồ sơ Sinh viên TalentLink](docs/screenshots/02-student-profile.svg)

### 5.3. Trang tìm kiếm Ứng viên Công khai cho Đối tác (`/partner/candidates`)
![Tìm kiếm ứng viên TalentLink](docs/screenshots/03-partner-candidates.svg)

### 5.4. Chi tiết Ứng viên (ẩn Email/SĐT) & Form gửi Yêu cầu phỏng vấn (`/partner/candidates/{id}`)
![Chi tiết ứng viên và gửi yêu cầu phỏng vấn](docs/screenshots/04-partner-candidate-detail.svg)

### 5.5. Trung tâm Thông báo (`/notifications`) & Luồng xử lý Phỏng vấn 3 bên
![Thông báo và luồng phỏng vấn 3 bên](docs/screenshots/05-interview-and-notifications.svg)

### 5.6. Dashboard Thống kê Quản trị bằng Chart.js (`/admin`)
![Dashboard thống kê quản trị Chart.js](docs/screenshots/06-admin-dashboard.svg)

---

## 6. Kịch bản Demo 15 phút & Tài liệu Dự án

- 🎬 **[Kịch bản Demo 15 phút cho buổi bảo vệ kèm dữ liệu demo (`docs/demo-script-15min.md`)](docs/demo-script-15min.md)**
- 🔐 **[Danh sách rà soát bảo mật & bằng chứng MockMvc (`docs/security.md`)](docs/security.md)**
- 📱 **[Báo cáo Responsive 375px/1366px & chuẩn hóa câu chữ (`docs/responsive-and-copy-review.md`)](docs/responsive-and-copy-review.md)**
- 📊 **[Công thức tính % hoàn thiện hồ sơ (`docs/profile-completeness-formula.md`)](docs/profile-completeness-formula.md)**
- ⚡ **[Chứng minh truy vấn gộp 1 SQL không N+1 (`docs/t4e7aac-profile-preview-sql-proof.md`)](docs/t4e7aac-profile-preview-sql-proof.md)**
- 🐳 **[Hướng dẫn Integration Test với Testcontainers MySQL (`docs/testcontainers-integration-test.md`)](docs/testcontainers-integration-test.md)**
- 🚀 **[Hướng dẫn Docker Compose & GitHub Actions CI (`docs/docker-and-ci.md`)](docs/docker-and-ci.md)**
- 🤝 **[Quy ước làm việc nhóm & Pull Request (`CONTRIBUTING.md`)](CONTRIBUTING.md)**
