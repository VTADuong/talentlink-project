# Bảng Theo dõi Lỗi (Issue Tracking Log) — Kiểm thử Luồng Xuyên suốt (`T4E7ABC`)

Tài liệu ghi nhận toàn bộ các lỗi (bugs/defects) phát hiện trong quá trình chạy thử luồng xuyên suốt 9 bước (Desktop 1366px & Mobile 375px) và trạng thái xử lý tới khi đóng hoàn tất.

| Mã Issue | Bước phát hiện | Mức độ | Mô tả lỗi phát hiện | Nguyên nhân gốc rễ | Cách khắc phục & PR liên kết | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :---: |
| **ISS-E2E-01** | Giai đoạn 2 & 4 (Mobile 375px) | **Cao** | Khi kiểm thử trên màn hình 375px ở các trang `/me/profile`, `/admin/reviews`, `/partner/candidates`, `/admin/interviews`, `/me/interviews`, toàn bộ thanh menu điều hướng và nút **Đăng xuất** bị ẩn và không có nút mở lại. | 11 trang dùng `<div class="collapse navbar-collapse">` nhưng thiếu nút `<button class="navbar-toggler">` để bật/tắt menu trên màn hình nhỏ. | Bổ sung nút `navbar-toggler` + `id="mainNavbar"` và nạp đầy đủ `bootstrap.bundle.min.js` trên toàn bộ 11 trang; bổ sung CSS responsive 375px trong `static/css/style.css` (`T4E7ABA`). | **Đã đóng (Closed)** |
| **ISS-E2E-02** | Giai đoạn 2 (Tải Avatar & Chứng chỉ) | **Cao** | Tải lên file script `.php`/`.html` cố tình đổi đuôi thành `.png` hoặc `.pdf` kèm giả mạo header `Content-Type: image/png` có thể vượt qua lớp kiểm tra đuôi file thông thường. | Bộ kiểm tra ban đầu chỉ đối chiếu phần mở rộng và `Content-Type` do client gửi lên, chưa kiểm tra chữ ký nhị phân đầu file. | Bổ sung kiểm tra **Magic Bytes** (`89 50 4E 47` cho PNG, `FF D8 FF` cho JPEG, `%PDF-` cho PDF) trong `AvatarService` & `CertificateService`, thêm header `X-Content-Type-Options: nosniff` và test MockMvc `SEC-05` (`T4E7AB8`). | **Đã đóng (Closed)** |
| **ISS-E2E-03** | Giai đoạn 6 & 7 (Điều hướng quay lại) | **Trung bình** | Khi Đối tác đi từ `/partner/shortlist` hoặc `/partner/interviews` sang trang chi tiết `/partner/candidates/{id}` rồi bấm nút **Quay lại**, hệ thống luôn đẩy về `/partner/candidates` thay vì trang trước đó. | `PartnerCandidateController` ban đầu chỉ cho phép `backUrl` bắt đầu bằng `/partner/candidates`. | Mở rộng kiểm tra whitelist `backUrl` an toàn cho phép `/partner/candidates`, `/partner/shortlist` và `/partner/interviews` (`T4E7AB3`, `T4E7AB4`). | **Đã đóng (Closed)** |
| **ISS-E2E-04** | Giai đoạn 8 & 9 (Hiển thị câu chữ) | **Thấp** | Một số vùng placeholder fallback khi template chưa có dữ liệu vẫn hiển thị chữ tiếng Anh thô (`Bio`, `Note`, `Admin note`, `Student note`, `Tech stack`). | Dùng văn bản tạm bằng tiếng Anh lúc tạo khung giao diện ban đầu. | Rà soát tự động toàn bộ 26 template, Việt hóa 100% nhãn/placeholder có dấu và thống nhất bảng thuật ngữ (`T4E7ABA`). | **Đã đóng (Closed)** |
| **ISS-E2E-05** | Giai đoạn 4 & 9 (Tương thích bộ test) | **Thấp** | Sau khi bổ sung thông báo tự động và mở rộng trạng thái phỏng vấn `FORWARDED`, nhãn trạng thái `PENDING` chuyển thành `"Đã gửi (Chờ chuyển)"` và redirect `/notifications` chưa đăng nhập trả `/login` khiến 2 assertion cũ bị lệch. | Test cũ so khớp chuỗi cứng `"Chờ phản hồi"` và `redirectedUrlPattern("**/login")`. | Cập nhật lại assertion khớp hành vi chuẩn mới và xác minh toàn bộ **130/130 bài kiểm thử tự động PASSED** (`T4E7AB5`, `T4E7AB6`, `T4E7ABC`). | **Đã đóng (Closed)** |

---

## Xác nhận đóng toàn bộ Issue
- Tổng số lỗi phát hiện: **5**
- Đã khắc phục & kiểm thử lại thành công: **5 / 5 (100%)**
- Số lỗi còn mở (Open): **0**
- Đã bổ sung thêm bài kiểm thử tự động xuyên suốt 9 bước [`EndToEndFlowTest.java`](../../src/test/java/com/talentlink/talentlink/service/EndToEndFlowTest.java) để chống hồi quy (regression) cho toàn bộ chuỗi nghiệp vụ.
