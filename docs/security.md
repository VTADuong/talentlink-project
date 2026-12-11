# Danh sách Rà soát Bảo mật (Security Audit Checklist) — TalentLink (`T4E7AB8`)

Tài liệu này ghi nhận kết quả rà soát 5 hạng mục bảo mật trọng yếu của hệ thống **TalentLink** và ánh xạ trực tiếp sang các bài kiểm thử tự động **MockMvc** trong [`SecurityAuditMockMvcTest.java`](../src/test/java/com/talentlink/talentlink/controller/SecurityAuditMockMvcTest.java).

---

## Bảng tổng hợp kết quả kiểm tra

| STT | Hạng mục bảo mật | Biện pháp phòng thủ đã triển khai | Bài test MockMvc chứng minh đã chặn | Trạng thái |
| :-: | :--- | :--- | :--- | :-: |
| 1 | **Truy cập chéo bằng đổi ID trên URL (IDOR / Broken Access Control)** | Mọi thao tác đọc/sửa/xóa tài nguyên riêng tư (`Education`, `Project`, `ProfileSkill`, `Certificate`, `InterviewRequest`, `Notification`) đều đối chiếu `ownerId` / `profileId` / `partnerUserId` với tài khoản đang đăng nhập từ `Authentication`, ném `ForbiddenOperationException` (**HTTP 403**). Hồ sơ chưa Công khai bị Đối tác truy cập `/partner/candidates/{id}` trả **HTTP 404**. | `sec01_IdorCrossUserEducationEditAndDeleteBlocked403`, `sec02_IdorCrossUserInterviewAndNotificationBlocked403`, `sec03_PartnerAccessingNonPublicProfileByIdReturns404` | **ĐẠT** |
| 2 | **Form thiếu CSRF token** | Bật `csrf(Customizer.withDefaults())` trong `SecurityConfig`; mọi form `POST` đều đính kèm `_csrf`. Request `POST` không kèm hoặc sai CSRF token bị chặn **HTTP 403 Forbidden** trước khi vào Controller. | `sec04_PostFormsWithoutCsrfTokenAreBlocked403` | **ĐẠT** |
| 3 | **Tải lên file độc hại (Malicious File Upload & Path Traversal)** | Kiểm tra chặt 4 lớp: (1) Dung lượng tối đa (Avatar/Logo ≤ 2MB, Chứng chỉ ≤ 5MB), (2) Whitelist đuôi file (`.jpg`, `.jpeg`, `.png`, `.pdf`), (3) Khớp `Content-Type`, (4) **Kiểm tra chữ ký nhị phân (Magic Bytes)** chống đổi đuôi script (`.php`/`.html`/`.jsp`/`.svg` đổi tên thành `.png`/`.pdf`). Lưu tên file ngẫu nhiên `UUID`, chuẩn hóa `Path.normalize().startsWith(uploadDir)` chống Path Traversal và trả header `X-Content-Type-Options: nosniff`. | `sec05_MaliciousFileUploadBlockedByExtensionContentTypeAndMagicBytes` | **ĐẠT** |
| 4 | **Lộ thông tin liên hệ (Email / Số điện thoại ứng viên)** | Tách riêng DTO góc nhìn Đối tác (`ProfilePreviewDto`, `CandidateCardDto`, `ShortlistCardDto`) tuyệt đối **không chứa trường `email` hay `phone`**. Giao diện `/partner/candidates`, `/partner/candidates/{id}`, `/partner/shortlist` và `/me/profile/preview` không bao giờ render email hay SĐT sinh viên. | `sec06_ContactInfoLeakagePreventedOnPartnerAndPreviewPages` | **ĐẠT** |
| 5 | **XSS khi hiển thị nội dung người dùng nhập (`th:text` thay vì `th:utext`)** | Rà soát 100% template trong `src/main/resources/templates/**`: **0** vị trí dùng `th:utext`, **0** vị trí dùng `[(...)]`. Toàn bộ dữ liệu người dùng nhập (`fullName`, `bio`, `headline`, `projectName`, `privateNote`, `note`, `studentResponseNote`...) đều render bằng `th:text` (tự động HTML-escape `<script>` thành `&lt;script&gt;`). Link dự án (`githubUrl`, `demoUrl`) validate bắt buộc `^https?://` chặn `javascript:`. | `sec07_XssPayloadsInUserContentAreHtmlEscaped` | **ĐẠT** |

---

## Chi tiết từng hạng mục rà soát

### 1. Chống truy cập chéo bằng đổi ID trên URL (IDOR)
- **Học vấn (`/me/educations/{id}/edit`, `POST /me/educations/{id}`, `POST /me/educations/{id}/delete`)**: `EducationService` luôn kiểm tra `education.getProfileId().equals(myProfile.getId())`; sai chủ sở hữu → `ForbiddenOperationException` → `GlobalExceptionHandler` trả **HTTP 403** (`error/403`).
- **Dự án (`/me/projects/{id}/**`), Kỹ năng (`/me/skills/{id}/delete`), Chứng chỉ (`/me/certificates/{id}/delete`, `/certificates/{id}/file`)**: Đều kiểm tra chủ hồ sơ (riêng `/certificates/{id}/file` chỉ cho chủ hồ sơ hoặc `ADMIN`).
- **Yêu cầu phỏng vấn (`/me/interviews/{id}/accept|decline`, `/partner/interviews/{id}/cancel`)**: `InterviewWorkflowService` & `PartnerInterviewService` kiểm tra đúng `profileId` của sinh viên / `partnerUserId` của đối tác; sai chủ sở hữu → **HTTP 403**.
- **Thông báo (`/notifications/{id}/open`)**: `NotificationService` đối chiếu `notification.getUserId().equals(currentUser.getId())`; sai chủ sở hữu → **HTTP 403**.
- **Chi tiết ứng viên (`/partner/candidates/{id}`)**: Nếu hồ sơ ở trạng thái `DRAFT`, `PENDING`, `REJECTED` hoặc `PRIVATE` → `ResourceNotFoundException` → **HTTP 404** (không tiết lộ sự tồn tại của hồ sơ riêng tư).

### 2. Chống tấn công CSRF trên mọi form `POST`
- `SecurityConfig` kích hoạt CSRF mặc định của Spring Security 6 cho toàn bộ endpoint thay đổi trạng thái (`POST`).
- Đã kiểm tra toàn bộ các form `POST` trên các nhánh `/me/**`, `/partner/**`, `/admin/**`, `/notifications/**`, `/change-password`, `/logout`: mọi form đều mang input ẩn `_csrf`.
- Mọi request `POST` thiếu `_csrf` (như gửi form cập nhật hồ sơ, thêm Shortlist, gửi yêu cầu phỏng vấn, duyệt hồ sơ, đánh dấu đọc tất cả thông báo) đều bị chặn **HTTP 403 Forbidden** và không gọi tới tầng Service.

### 3. Chống tải file độc hại (Malicious File Upload)
- **Avatar (`AvatarService`)**: Chỉ cho `.jpg`, `.jpeg`, `.png` ≤ 2MB; kiểm tra khớp `Content-Type` (`image/jpeg`, `image/png`) VÀ kiểm tra **Magic Bytes** (`FF D8 FF` cho JPEG, `89 50 4E 47 0D 0A 1A 0A` cho PNG).
- **Chứng chỉ (`CertificateService`)**: Chỉ cho `.pdf`, `.jpg`, `.jpeg`, `.png` ≤ 5MB; kiểm tra khớp `Content-Type` VÀ kiểm tra **Magic Bytes** (`%PDF-`, JPEG, PNG).
- **Chống Path Traversal & thực thi trực tiếp**:
  - Tên file lưu trên ổ đĩa luôn sinh ngẫu nhiên bằng `UUID.randomUUID() + "." + extension` (không dùng `originalFilename`).
  - Luôn kiểm tra `targetPath.normalize().startsWith(uploadDir)`.
  - Trả header `X-Content-Type-Options: nosniff` chống MIME-sniffing trên trình duyệt.

### 4. Chống lộ thông tin liên hệ (Email & Số điện thoại sinh viên)
- `ProfilePreviewDto`, `CandidateCardDto`, `ShortlistCardDto` được thiết kế theo nguyên tắc **Data Minimization**: không định nghĩa bất kỳ thuộc tính `email` hoặc `phone` nào.
- Kiểm tra toàn bộ template trong `templates/partner/**` và `templates/me/profile-preview.html`: không có bất kỳ biểu thức nào truy xuất email hay số điện thoại của ứng viên.

### 5. Chống XSS khi hiển thị nội dung người dùng nhập
- Rà soát toàn bộ `src/main/resources/templates/**/*.html` bằng grep tự động:
  - Số lần xuất hiện `th:utext`: **0**.
  - Số lần xuất hiện biểu thức inline không escape `[(...)]`: **0**.
- Mọi dữ liệu do người dùng nhập (`fullName`, `bio`, `desiredPosition`, `privateNote`, `note`, `rejectionReason`...) đều hiển thị bằng `th:text`, được Thymeleaf tự động mã hóa HTML (`<` → `&lt;`, `>` → `&gt;`, `"` → `&quot;`).
- Các trường URL công khai (`ProjectDto.githubUrl`, `ProjectDto.demoUrl`, `PartnerCompanyDto.website`) chỉ chấp nhận giao thức `http://` hoặc `https://` (`@Pattern`), ngăn chặn tấn công `javascript:` URI XSS.
- Spring Security tự động đính kèm các HTTP Security Headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Cache-Control: no-cache, no-store`).

---

## Cách chạy kiểm thử xác minh
Bộ test [`SecurityAuditMockMvcTest.java`](../src/test/java/com/talentlink/talentlink/controller/SecurityAuditMockMvcTest.java) gồm 7 kịch bản MockMvc chuyên biệt phủ đủ cả 5 hạng mục trên (cùng toàn bộ bộ test dự án) đều **PASSED 100%**.
