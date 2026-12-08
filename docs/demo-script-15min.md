# Kịch bản Demo 15 phút — Buổi Bảo vệ Dự án **TalentLink** (`T4E7ABB`)

Tài liệu này là kịch bản trình bày chuẩn **15 phút** cho buổi bảo vệ sản phẩm TalentLink, kèm sẵn **bộ dữ liệu demo copy-paste** và **gợi ý trả lời câu hỏi Hội đồng**.

---

## 1. Checklist chuẩn bị trước giờ bảo vệ (02 phút trước giờ G)

1. Khởi động MySQL 8.0+ và chạy ứng dụng:
   ```bash
   ./mvnw spring-boot:run
   ```
2. Mở sẵn **3 cửa sổ trình duyệt độc lập** (Chrome Profile 1, Chrome Incognito, Safari/Edge) để đăng nhập song song 3 vai trò mà không phải đăng xuất qua lại:
   - **Cửa sổ 1 (Sinh viên):** `student01@talentlink.demo` / `123456aA@`
   - **Cửa sổ 2 (Quản trị viên):** `admin@talentlink.demo` / `123456aA@`
   - **Cửa sổ 3 (Đối tác):** `partner1@talentlink.demo` / `123456aA@`
3. Mở sẵn 1 tab IDE hiển thị file `docs/security.md` và kết quả chạy bộ test tự động (`129/129 PASSED`).

---

## 2. Bộ Dữ liệu Demo sẵn sàng copy-paste

### A. Dữ liệu bổ sung Hồ sơ Sinh viên (`student01@talentlink.demo`)
- **Dự án cá nhân mới (`/me/profile#section-projects`)**:
  - Tên dự án: `TalentLink Recruitment Portal`
  - Vai trò: `Backend Developer`
  - Công nghệ dùng: `Java 17, Spring Boot, Spring Security, MySQL, Flyway, Bootstrap 5`
  - Link GitHub: `https://github.com/VTADuong/talentlink-project`
  - Link Demo: `https://talentlink-demo.example.com`
  - Mô tả: `Xây dựng nền tảng kết nối sinh viên và doanh nghiệp tuyển dụng, hỗ trợ kiểm duyệt hồ sơ, tìm kiếm ứng viên bằng JPA Specification và điều phối lịch phỏng vấn 3 bên.`
- **Ảnh đại diện (`/me/profile`)**: 1 file ảnh `.png` hoặc `.jpg` dung lượng < 2MB.

### B. Dữ liệu Công ty Đối tác (`partner1@talentlink.demo` — `/partner/company`)
- Tên công ty: `Rikkei Software Demo`
- Lĩnh vực: `Phát triển phần mềm & Công nghệ thông tin`
- Quy mô: `500+ nhân sự`
- Địa chỉ: `Tầng 21, Tòa nhà Handico, Phạm Hùng, Nam Từ Liêm, Hà Nội`
- Website: `https://rikkeisoft.com`
- Giới thiệu: `Doanh nghiệp công nghệ hàng đầu hợp tác đào tạo và tuyển dụng thực tập sinh, Fresher Java / ReactJS chất lượng cao.`

### C. Dữ liệu Shortlist & Yêu cầu phỏng vấn (`partner1@talentlink.demo`)
- **Ghi chú riêng Shortlist**: `Ứng viên nắm chắc Java Core và Spring Boot, ưu tiên phỏng vấn vòng kỹ thuật tuần này.`
- **Form Gửi yêu cầu phỏng vấn (`/partner/candidates/{id}`)**:
  - Vị trí phỏng vấn: `Java Backend Fresher (Team Core)`
  - Hình thức: `Trực tuyến (Online)`
  - Thời gian đề xuất: `20/12/2026 09:30` *(chọn ngày sau thời điểm hiện tại)*
  - Ghi chú: `Buổi phỏng vấn kỹ thuật kéo dài 45 phút qua Google Meet, nội dung trao đổi Java Core, Spring Boot, SQL và dự án cá nhân.`
- **Ghi chú Admin khi chuyển (`/admin/interviews`)**: `Hồ sơ và lịch phù hợp, mời sinh viên xác nhận tham gia.`
- **Phản hồi Sinh viên khi chấp nhận (`/me/interviews`)**: `Em xác nhận tham gia đúng giờ và đã sẵn sàng cho buổi phỏng vấn.`

### D. Dữ liệu kiểm thử lỗi & bảo mật trực tiếp
- **Tài khoản bị khóa**: `locked@talentlink.demo` / `123456aA@` → chứng minh chặn đăng nhập và báo rõ lý do.
- **Lý do từ chối ngắn**: `thiếu` → chứng minh hệ thống bắt buộc ghi lý do từ chối rõ ràng.
- **File giả mạo độc hại**: Đổi tên 1 file `.txt` chứa `<?php echo 1; ?>` thành `fake.png` tải lên Avatar → bị chặn bởi kiểm tra **Magic Bytes**.
- **URL IDOR**: Dùng tài khoản `student01@talentlink.demo` đổi URL sang `/me/educations/2/edit` (của `student02`) → hệ thống trả trang **403 Forbidden**.

---

## 3. Timeline Trình bày Chi tiết (15 phút)

| Thời gian | Phân đoạn | Thao tác trực tiếp trên màn hình | Điểm nhấn kỹ thuật cần nói |
| :--- | :--- | :--- | :--- |
| **00:00 – 01:30** | **1. Mở đầu & Kiến trúc** | Mở `http://localhost:8080/` → bấm Đăng nhập (`/login`) → thử đăng nhập tài khoản bị khóa `locked@talentlink.demo` để thấy thông báo lỗi rõ lý do. | Kiến trúc phân tầng Spring Boot 4 (Java 17), MySQL + Flyway, Spring Security 6 bật CSRF & phân quyền 3 vai trò (`/me/**`, `/partner/**`, `/admin/**`). |
| **01:30 – 04:00** | **2. Luồng Sinh viên (Hồ sơ & Gửi duyệt)** | Đăng nhập `student01@talentlink.demo` → mở `/me/profile` → chỉ thanh tiến độ **% hoàn thiện** và danh sách phần còn thiếu (bấm vào nhảy đúng mục) → thêm 1 Dự án cá nhân (dữ liệu mục 2A) → thấy % hoàn thiện tăng vượt ngưỡng `>= 60%` → mở **Xem trước hồ sơ** (`/me/profile/preview`) chứng minh ẩn Email & SĐT → bấm **Gửi duyệt công khai** (`DRAFT → PENDING`). | Công thức trọng số 6 phần (100%), ràng buộc gửi duyệt (`>= 60%` & `>= 3` kỹ năng), State Machine chặn chuyển sai thứ tự, trang Xem trước dùng **1 câu SQL gộp (`LEFT JOIN FETCH` + `@EntityGraph`) không N+1**. |
| **04:00 – 06:00** | **3. Luồng Admin duyệt hồ sơ** | Chuyển sang cửa sổ **Admin** (`admin@talentlink.demo`) → mở `/admin/reviews` → mở chi tiết hồ sơ của Sinh viên 01 → thử bấm Từ chối bỏ trống lý do (bị chặn) → bấm **Duyệt công khai** (`PENDING → APPROVED`) → chuyển nhanh sang cửa sổ Sinh viên F5 thấy **chuông Header hiện số `1`**, bấm vào thông báo mở đúng `/me/profile` và tự đánh dấu đã đọc. | Lưu đầy đủ lịch sử duyệt (`profile_review_logs`), tự động tạo thông báo `PROFILE_APPROVED` cho Sinh viên, cơ chế `NotificationModelAdvice` cập nhật chuông toàn cục. |
| **06:00 – 09:00** | **4. Luồng Đối tác (Tìm ứng viên, Chi tiết, Shortlist, Mời PV)** | Chuyển sang cửa sổ **Đối tác** (`partner1@talentlink.demo`) → mở `/partner/company` cập nhật thông tin công ty → mở `/partner/candidates` lọc `keyword=Java`, chọn nhiều kỹ năng `Java + Spring Boot`, `minLevel=3`, sắp xếp theo `% hoàn thiện` → **chỉ URL giữ toàn bộ bộ lọc GET** → bấm **Thêm Shortlist** kèm ghi chú (mục 2C) → mở `/partner/shortlist` xem phân trang → vào **Xem chi tiết hồ sơ** (`/partner/candidates/{id}`): chỉ rõ Email/SĐT bị ẩn, thử đổi ID sang hồ sơ riêng tư thấy trả **404** → điền form **Gửi yêu cầu phỏng vấn** (mục 2C) → bấm gửi (chuyển về `/partner/interviews`, trạng thái `Đã gửi`). | Tìm kiếm động bằng **JPA Specification** (batch-load chống N+1), Shortlist chống trùng bằng cả nghiệp vụ và **`UNIQUE(partner_user_id, profile_id)`**, yêu cầu phỏng vấn validate thời gian `> hiện tại` và chặn gửi trùng khi đang xử lý. |
| **09:00 – 11:30** | **5. Luồng Xử lý Phỏng vấn 3 bên & Thông báo** | 1. Cửa sổ **Admin**: Chuông báo có yêu cầu phỏng vấn mới → bấm mở `/admin/interviews` → bấm **Chuyển cho sinh viên** (`PENDING → FORWARDED`).<br>2. Cửa sổ **Sinh viên**: Chuông báo lời mời phỏng vấn mới → bấm mở `/me/interviews` → bấm **Chấp nhận & Chốt lịch hẹn** (`FORWARDED → ACCEPTED`) → hiện khung xanh **Lịch hẹn phỏng vấn đã chốt: 20/12/2026 09:30**.<br>3. Cửa sổ **Đối tác**: Chuông báo ứng viên đã chốt lịch → mở `/partner/interviews` thấy trạng thái **Đã chấp nhận (Chốt lịch hẹn)** kèm ngày giờ chốt; bấm nút **Đọc tất cả** trên `/notifications`. | Luồng trạng thái khép kín 3 bên (`PENDING → FORWARDED → ACCEPTED/DECLINED`, Admin hủy `CANCELLED` khi cần), cô lập dữ liệu tuyệt đối: mỗi bên chỉ thấy yêu cầu liên quan đến mình. |
| **11:30 – 13:30** | **6. Dashboard Chart.js, Bảo mật & Responsive 375px** | 1. Cửa sổ **Admin**: mở `/admin` trình diễn 4 thẻ KPI và **4 biểu đồ Chart.js** (Hồ sơ theo trạng thái, Top 10 kỹ năng, Phỏng vấn theo trạng thái, Đăng ký mới 30 ngày).<br>2. Mở Chrome DevTools chọn kích thước **375px (iPhone SE)** → mở menu Hamburger `navbar-toggler`, cuộn trang không bị tràn ngang.<br>3. Demo nhanh 1 case bảo mật IDOR (`/me/educations/2/edit` trả `403`) và mở `docs/security.md`. | Toàn bộ số liệu Dashboard lấy bằng **4 câu truy vấn gộp `GROUP BY`** trực tiếp dưới DB (không `findAll()`). Upload kiểm tra **Magic Bytes**, 100% template dùng `th:text` (0 `th:utext`). |
| **13:30 – 15:00** | **7. Tổng kết & Kiểm thử tự động** | Mở màn hình kết quả test: **129/129 bài test tự động PASSED (0 failed)** (gồm Sprint 1, Sprint 2 Service + MockMvc và bộ `SecurityAuditMockMvcTest`). Cảm ơn Hội đồng và mời đặt câu hỏi. | Khẳng định chất lượng mã nguồn, độ phủ test tự động và quy trình Git/PR chuẩn theo từng mã task. |

---

## 4. Gợi ý trả lời 5 câu hỏi thường gặp của Hội đồng

1. **Làm sao tránh lỗi truy vấn N+1 ở trang xem trước hồ sơ và trang tìm kiếm ứng viên?**
   - Trang xem trước (`/me/profile/preview`) & chi tiết ứng viên (`/partner/candidates/{id}`) dùng **1 câu JPQL duy nhất** kết hợp `LEFT JOIN FETCH` + `@EntityGraph` (chuyển collection sang `Set` để tránh `MultipleBagFetchException`, có bằng chứng log SQL trong `docs/t4e7aac-profile-preview-sql-proof.md`).
   - Trang tìm ứng viên (`/partner/candidates`) dùng `JpaSpecificationExecutor` phân trang `Profile`, sau đó batch-load `User` (`findAllById`) và `ProfileSkill` (`findByProfileIdIn`) theo đúng danh sách ID của trang hiện tại (số câu SQL cố định, không phụ thuộc số lượng ứng viên).

2. **Dashboard `/admin` có tải toàn bộ bảng lên RAM để đếm bằng Java Stream không?**
   - **Không.** Cả 4 nhóm số liệu trong `AdminDashboardService` đều dùng truy vấn gộp **`GROUP BY` / `COUNT`** trực tiếp dưới CSDL (`countProfilesGroupedByApprovalStatus`, `findTopPopularSkills(PageRequest.of(0, 10))`, `countInterviewsGroupedByStatus`, `countNewRegistrationsByDaySince`). `AdminDashboardServiceTest` đã dùng Mockito xác minh `verify(..., never()).findAll()` trên cả 4 repository.

3. **Nếu kẻ tấn công đổi đuôi file `.php` hoặc `.html` thành `.png` và giả mạo `Content-Type: image/png` thì sao?**
   - Hệ thống kiểm tra **4 lớp** trong `AvatarService` và `CertificateService`: (1) Dung lượng tối đa, (2) Whitelist phần mở rộng, (3) Khớp `Content-Type`, và (4) **Kiểm tra chữ ký nhị phân (Magic Bytes)** (`89 50 4E 47` cho PNG, `FF D8 FF` cho JPEG, `%PDF-` cho PDF). Tên file lưu luôn sinh ngẫu nhiên bằng `UUID`, chuẩn hóa đường dẫn chống Path Traversal và trả header `X-Content-Type-Options: nosniff`.

4. **Làm sao đảm bảo Sinh viên / Đối tác không xem hay sửa chéo dữ liệu bằng cách đổi ID trên URL?**
   - Tầng Service luôn lấy tài khoản đang đăng nhập từ `Authentication.getName()` (không tin `userId` từ client), đối chiếu `profileId` / `partnerUserId` / `userId` của bản ghi và ném `ForbiddenOperationException` (**HTTP 403**) nếu không khớp. Với hồ sơ không Công khai, Đối tác đổi ID bị trả **HTTP 404** để không lộ thông tin tồn tại. Đã chứng minh bằng `SecurityAuditMockMvcTest` (`SEC-01`, `SEC-02`, `SEC-03`).

5. **Vì sao luồng phỏng vấn phải đi qua Quản trị viên (`Đã gửi → Đã chuyển → Chấp nhận/Từ chối`)?**
   - Đóng vai trò lớp trung gian kiểm soát chất lượng lời mời tuyển dụng, bảo vệ sinh viên khỏi spam/tin tuyển dụng giả mạo, cho phép Quản trị viên hủy yêu cầu khi phát hiện bất thường và đảm bảo lịch hẹn chỉ chính thức chốt (`scheduledAt`) khi chính Sinh viên xác nhận đồng ý.
