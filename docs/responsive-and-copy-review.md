# Rà soát Responsive (375px & 1366px) và Câu chữ Tiếng Việt — TalentLink (`T4E7ABA`)

## 1. Chuẩn hóa Responsive cho màn hình **375px** (Di động) và **1366px** (Laptop)

### Những vấn đề phát hiện và đã khắc phục triệt để
1. **Menu điều hướng bị ẩn hoàn toàn ở 375px (11 trang)**:
   - Trước rà soát, 11 trang có `<div class="collapse navbar-collapse">` nhưng thiếu nút `<button class="navbar-toggler">` nên trên màn hình di động 375px người dùng không mở được menu và không thấy nút Đăng xuất.
   - **Đã sửa**: Bổ sung nút Hamburger `navbar-toggler` (`aria-label="Mở menu điều hướng"`) liên kết `data-bs-target="#mainNavbar"` và nạp đầy đủ `bootstrap.bundle.min.js` trên toàn bộ 11 trang (`admin/interviews`, `admin/reviews`, `admin/skills`, `admin/users`, `me/interviews`, `me/profile`, `me/profile-preview`, `partner/candidates`, `partner/company`, `partner/interviews`, `partner/shortlist`).
2. **Chống tràn ngang (Horizontal Overflow) trên màn hình 375px**:
   - Nâng cấp [`static/css/style.css`](../src/main/resources/static/css/style.css) và gắn đồng bộ vào tất cả 26 trang độc lập:
     - `html, body { max-width: 100%; overflow-x: hidden; }`
     - Tự động ngắt dòng chuỗi dài (email, đường dẫn GitHub/Demo, ghi chú) qua `overflow-wrap: anywhere; word-break: break-word;`.
     - Tại `@media (max-width: 575.98px)`: thu gọn padding thẻ (`.card.p-4`, `.card-body.p-4` → `1rem`), cho phép `.badge` dài tự xuống dòng, các form ngang tự động xuống dòng hợp lý (`flex-wrap: wrap`) và phân trang `.pagination` tự wrap.
     - Toàn bộ bảng dữ liệu đều nằm trong `.table-responsive`.
3. **Bố cục chuẩn trên màn hình 1366px**:
   - Container chuẩn `max-width: 1260px` (`@media (min-width: 1200px)`), lưới Bootstrap 12 cột (`col-lg-4` / `col-lg-8`, `col-lg-5` / `col-lg-7`, `col-md-3` / `col-lg-6`) căn đều hai bên, không thừa khoảng trống và không bể hàng.

---

## 2. Bảng thống nhất thuật ngữ & câu chữ tiếng Việt có dấu

| Khái niệm | Cách gọi thống nhất toàn hệ thống |
| :--- | :--- |
| Người dùng học viên | **Sinh viên** (vai trò `STUDENT`) |
| Doanh nghiệp tuyển dụng | **Đối tác** (vai trò `PARTNER`) |
| Người quản lý hệ thống | **Quản trị viên** (vai trò `ADMIN`) |
| Hồ sơ cá nhân | **Hồ sơ của tôi** (`/me/profile`), **Xem trước hồ sơ** (`/me/profile/preview`) |
| Trạng thái duyệt hồ sơ | **Riêng tư** (`DRAFT`) → **Chờ duyệt** (`PENDING`) → **Công khai** (`APPROVED`) / **Bị từ chối** (`REJECTED`) |
| Danh sách ứng viên lưu | **Shortlist của tôi** (`/partner/shortlist`) |
| Quy trình phỏng vấn | **Đã gửi** (`PENDING`) → **Đã chuyển cho sinh viên** (`FORWARDED`) → **Đã chấp nhận (Chốt lịch hẹn)** (`ACCEPTED`) / **Đã từ chối** (`DECLINED`) / **Đã hủy** (`CANCELLED`) |
| Thông báo | **Thông báo** (`/notifications`), nút **Đọc tất cả** |
| Tài khoản & Bảo mật | **Đăng nhập**, **Đăng ký sinh viên**, **Quên mật khẩu**, **Đổi mật khẩu**, **Đăng xuất** |

### Rà soát câu chữ & thông báo lỗi
- **0** thông báo lỗi tiếng Việt không dấu trong toàn bộ DTO Validation (`@NotBlank`, `@Size`, `@Pattern`, `@Email`), Service (`BusinessException`, `ForbiddenOperationException`, `ResourceNotFoundException`) và Flash messages.
- Đã Việt hóa toàn bộ nhãn/placeholder tiếng Anh còn sót trong các template (`Bio` → `Giới thiệu bản thân`, `Note` → `Ghi chú`, `Admin note` → `Ghi chú của Quản trị viên`, `Student note` → `Phản hồi của Sinh viên`, `Tech stack` → `Công nghệ sử dụng`).
- Toàn bộ 26 trang đều có `lang="vi"`, `<meta charset="UTF-8">` và `<meta name="viewport" content="width=device-width, initial-scale=1.0">`.
