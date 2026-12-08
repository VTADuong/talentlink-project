# Biên bản Review Sprint 1 & Danh sách Issue sửa đổi (Buổi Demo Thứ 6 - 27/11/2026)

- **Mã Task LMS**: `T4E7AAB` — *Sửa theo review buổi 27/11*
- **Yêu cầu đề bài**: *Sau buổi demo sprint 1 (thứ 6 27/11), ghi các góp ý của mentor thành issue và sửa hết; mỗi góp ý có PR liên kết.*
- **Sprint**: Sprint 2 (27/11 – 03/12/2026)
- **Người thực hiện**: Vũ Thị Ánh Dương (TSU K01 - 163)

---

## Tổng hợp 4 Góp ý của Mentor & Trạng thái khắc phục

| STT | Góp ý của Mentor (Issue) | Files đã sửa | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Đồng bộ tên vai trò (`STUDENT`, `PARTNER`, `ADMIN`) & đường dẫn điều hướng trên Header và Trang chủ | `templates/fragments/header.html`, `templates/index.html` | Đã sửa |
| 2 | Hiển thị Ảnh đại diện (hoặc chữ cái đầu tên) & mở quyền tải ảnh `/avatars/**` trên Dashboard Sinh viên | `RoleHomeController.java`, `templates/dashboard/student-home.html`, `SecurityConfig.java` | Đã sửa |
| 3 | Hoàn thiện xử lý lỗi toàn cục (hiển thị đúng `userFriendlyMessage` trên `error.html`, tách thông báo giới hạn 2MB ảnh đại diện và 5MB chứng chỉ) | `GlobalExceptionHandler.java`, `ErrorPageController.java` | Đã sửa |
| 4 | Bổ sung kiểm tra mật khẩu mới không trùng mật khẩu cũ, mã hóa an toàn query param `email` khi redirect OTP và bổ sung kiểm thử MockMvc | `PasswordController.java`, `Sprint1ControllerMockMvcTest.java` | Đã sửa |

---

## Chi tiết từng Góp ý (Issue) & Giải pháp

### Issue #1 — Đồng bộ vai trò (`STUDENT`, `PARTNER`, `ADMIN`) và đường dẫn điều hướng trên Header & Trang chủ
- **Vấn đề Mentor góp ý**:
  - Thanh điều hướng dùng chung (`templates/fragments/header.html`) và trang chủ (`templates/index.html`) vẫn giữ tên role cũ (`CANDIDATE`, `RECRUITER`) và URL cũ (`/candidate/profile`, `/admin/accounts`), chưa khớp với `SecurityConfig` (`STUDENT`, `PARTNER`, `ADMIN` và `/me/profile`, `/admin/users`, `/admin/skills`).
- **Cách sửa**:
  - Đồng bộ toàn bộ `sec:authorize="hasRole(...)"` sang `STUDENT`, `PARTNER`, `ADMIN`.
  - Cập nhật đường dẫn điều hướng về `/me/profile`, `/me/dashboard`, `/partner/dashboard`, `/admin/users`, `/admin/skills`, `/change-password`.
  - Bổ sung trường CSRF token ẩn trong form đăng xuất trên Header chung.

### Issue #2 — Đồng bộ hiển thị Ảnh đại diện / Chữ cái đầu tên trên Dashboard Sinh viên (`/me/dashboard`)
- **Vấn đề Mentor góp ý**:
  - Khi sinh viên tải ảnh đại diện ở `/me/profile` rồi quay về `/me/dashboard`, giao diện chưa hiển thị ảnh đại diện (hoặc vòng tròn chữ cái đầu tên) và đường dẫn `/avatars/**` chưa được khai báo cho phép truy cập trong `SecurityConfig`.
- **Cách sửa**:
  - Tiêm `AvatarService` vào `RoleHomeController` để truyền `avatarInitial` và `studentProfile.avatarUrl` ra view `templates/dashboard/student-home.html`.
  - Bổ sung `/avatars/**` vào danh sách tài nguyên tĩnh cho phép truy cập trong `SecurityConfig`.

### Issue #3 — Khắc phục lỗi hiển thị thông báo trên trang lỗi chung & tách thông báo dung lượng upload (2MB vs 5MB)
- **Vấn đề Mentor góp ý**:
  - Trong `GlobalExceptionHandler.handleBusinessException`, model đang gán `errorMessage` nhưng `templates/error/error.html` đọc `userFriendlyMessage` dẫn tới không hiển thị đúng thông báo nghiệp vụ.
  - Khi vượt dung lượng upload ở form ảnh đại diện (`/me/profile/avatar`, giới hạn 2MB), hệ thống lại báo chung là 5MB của chứng chỉ.
- **Cách sửa**:
  - Gán thêm `userFriendlyMessage` trong `GlobalExceptionHandler.handleBusinessException`.
  - Phân biệt URI `/avatar` (báo lỗi vượt quá 2MB JPG/PNG) và chứng chỉ (báo lỗi vượt quá 5MB PDF/JPG/PNG) trong `handleMaxUploadSizeExceededException`.
  - Bổ sung đầy đủ các endpoint `/error/403`, `/error/404`, `/error/500`, `/error/error` tại `ErrorPageController`.

### Issue #4 — Chặn đổi mật khẩu mới trùng mật khẩu cũ & bổ sung kiểm thử tự động MockMvc
- **Vấn đề Mentor góp ý**:
  - Form đổi mật khẩu (`/change-password`) chưa kiểm tra trường hợp người dùng nhập mật khẩu mới trùng hệt mật khẩu cũ.
  - Redirect `/reset-password?email=...` nối chuỗi trực tiếp thay vì dùng `RedirectAttributes.addAttribute(...)`.
  - Cần bổ sung kiểm thử MockMvc cho trang lỗi thân thiện và luật validate mật khẩu mới không trùng mật khẩu cũ.
- **Cách sửa**:
  - Bổ sung kiểm tra `currentPassword.equals(newPassword)` và dùng `redirectAttributes.addAttribute("email", normalizedEmail)` trong `PasswordController`.
  - Bổ sung 2 test case mới trong `Sprint1ControllerMockMvcTest` (tổng cộng **28/28 test chạy xanh**).
