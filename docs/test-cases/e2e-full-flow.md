# Kịch bản Kiểm thử Luồng Xuyên suốt (End-to-End Test Cases) — TalentLink (`T4E7ABC`)

- **Phạm vi:** Luồng nghiệp vụ xuyên suốt 9 bước từ đầu đến cuối qua cả 3 vai trò (**Sinh viên → Quản trị viên → Đối tác → Quản trị viên → Sinh viên → Đối tác**).
- **Môi trường kiểm thử:** Spring Boot 4.2.0 (Java 17), MySQL 8.0, Chrome Desktop (1366px) & Mobile Emulation (375px).
- **Ngày chạy kiểm thử:** 08/12/2026 | **Người thực hiện:** Vũ Thị Ánh Dương (TSU K01 - 163).
- **Tổng kết:** **18/18 Test Case ĐẠT (PASSED)** — 100% lỗi phát hiện trong quá trình chạy thử đã được ghi thành Issue và đóng hoàn tất (xem [`issue-tracking-log.md`](issue-tracking-log.md)).

---

## Sơ đồ Luồng Xuyên suốt 9 Bước

```text
[1] Sinh viên đăng ký (/register)
        ↓
[2] Làm hồ sơ: Cơ bản + Avatar + Học vấn + ≥3 Kỹ năng + Dự án + Chứng chỉ (/me/profile)
        ↓
[3] Sinh viên gửi duyệt công khai (DRAFT → PENDING)
        ↓
[4] Admin duyệt hồ sơ (/admin/reviews: PENDING → APPROVED / PUBLIC) → 🔔 Báo Sinh viên
        ↓
[5] Đối tác tìm thấy ứng viên (/partner/candidates) & Xem chi tiết ẩn Email/SĐT (/partner/candidates/{id})
        ↓
[6] Đối tác thêm ứng viên vào Shortlist kèm ghi chú riêng (/partner/shortlist)
        ↓
[7] Đối tác gửi yêu cầu phỏng vấn (/partner/candidates/{id} → PENDING) → 🔔 Báo Admin
        ↓
[8] Admin chuyển yêu cầu phỏng vấn cho Sinh viên (/admin/interviews: PENDING → FORWARDED) → 🔔 Báo Sinh viên
        ↓
[9] Sinh viên chấp nhận & CHỐT LỊCH HẸN (/me/interviews: FORWARDED → ACCEPTED) → 🔔 Báo Đối tác (/partner/interviews)
```

---

## Chi tiết 18 Kịch bản Kiểm thử Tay

### Giai đoạn 1 — Sinh viên đăng ký tài khoản
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-01** | Đăng ký sinh viên hợp lệ | Mở `/register`, nhập Họ tên `Trần Gia Bảo`, Email `giabao.e2e@talentlink.demo`, Mật khẩu `123456aA@`, Nhập lại `123456aA@`, bấm **Đăng ký**. | Tạo tài khoản `ROLE_STUDENT` (mật khẩu BCrypt), tự tạo hồ sơ trống ở trạng thái **Riêng tư (`DRAFT`/`PRIVATE`)**, chuyển về `/login` kèm thông báo thành công. | Đúng mong đợi. | **PASS** |
| **E2E-02** | Đăng ký lỗi trùng email / sai mật khẩu | Mở `/register`, nhập lại `giabao.e2e@talentlink.demo` và mật khẩu nhập lại không khớp. | Giữ nguyên form, báo lỗi tiếng Việt có dấu ngay dưới field Email & Xác nhận mật khẩu, không tạo bản ghi mới. | Đúng mong đợi. | **PASS** |

### Giai đoạn 2 — Làm hồ sơ & Hoàn thiện hồ sơ
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-03** | Cập nhật thông tin cơ bản & tải Avatar | Đăng nhập `giabao.e2e@talentlink.demo` → mở `/me/profile` → nhập Vị trí `Java Backend Fresher`, Địa điểm `Hà Nội`, Ngày sinh `15/05/2004`, SĐT `0912345678`, Giới thiệu → Lưu; tải ảnh PNG < 2MB. | Lưu thành công, ảnh đại diện hiển thị ngay, thanh tiến độ tăng **35%** (25% cơ bản + 10% avatar). | Đúng mong đợi. | **PASS** |
| **E2E-04** | Thêm Học vấn, 3 Kỹ năng & 1 Dự án | Thêm Học vấn (`ĐH Công Nghệ Hà Nội`, GPA `3.55`), thêm 3 Kỹ năng (`Java 4/5`, `Spring Boot 4/5`, `MySQL 3/5`), thêm 1 Dự án kèm link GitHub `https://github.com/VTADuong/talentlink-project`. | Thanh tiến độ đạt **90%** (đủ ≥ 60% và ≥ 3 kỹ năng); danh sách phần còn thiếu chỉ còn mục *Chứng chỉ (+10%)*, bấm vào cuộn đúng `#section-certificates`. | Đúng mong đợi. | **PASS** |
| **E2E-05** | Xem trước hồ sơ đúng như Đối tác thấy | Bấm **Xem trước hồ sơ** (`/me/profile/preview`). | Hiển thị đủ 5 khối (Thông tin, Học vấn, Kỹ năng theo nhóm, Dự án, Chứng chỉ); **ẩn tuyệt đối Email & SĐT**; SQL chỉ chạy 1 câu gộp `LEFT JOIN FETCH`. | Đúng mong đợi. | **PASS** |

### Giai đoạn 3 — Sinh viên gửi duyệt
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-06** | Gửi duyệt hồ sơ khi chưa đủ điều kiện *(Negative)* | Dùng tài khoản mới đạt 25% & 0 kỹ năng bấm **Gửi duyệt công khai**. | Hệ thống chặn (`BusinessException`), giữ nguyên trạng thái `DRAFT` và báo rõ thiếu % hoàn thiện & số kỹ năng tối thiểu. | Đúng mong đợi. | **PASS** |
| **E2E-07** | Gửi duyệt hồ sơ đủ điều kiện (`DRAFT → PENDING`) | Trên tài khoản `giabao.e2e@talentlink.demo` (90%, 3 kỹ năng), bấm **Gửi duyệt công khai**. | Trạng thái chuyển sang **Chờ duyệt (`PENDING`)**, hiện nút **Rút về Riêng tư**; hồ sơ vẫn chưa hiển thị với Đối tác. | Đúng mong đợi. | **PASS** |

### Giai đoạn 4 — Admin duyệt hồ sơ
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-08** | Admin từ chối thiếu lý do *(Negative)* | Đăng nhập `admin@talentlink.demo` → mở `/admin/reviews` → mở hồ sơ `Trần Gia Bảo` → bấm **Từ chối** để trống lý do. | Chặn thao tác, giữ trạng thái `PENDING`, yêu cầu bắt buộc nhập lý do từ chối (tối thiểu 5 ký tự). | Đúng mong đợi. | **PASS** |
| **E2E-09** | Admin duyệt công khai (`PENDING → APPROVED`) | Bấm **Duyệt công khai** với ghi chú `Hồ sơ đầy đủ, đạt tiêu chuẩn`. | Hồ sơ chuyển **Công khai (`APPROVED`/`PUBLIC`)**, lưu lịch sử duyệt vào `profile_review_logs`, sinh thông báo `PROFILE_APPROVED` cho Sinh viên (chuông của Sinh viên tăng +1). | Đúng mong đợi. | **PASS** |

### Giai đoạn 5 — Đối tác tìm thấy & Xem chi tiết ứng viên
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-10** | Đối tác lọc ứng viên theo nhiều kỹ năng & giữ URL | Đăng nhập `partner1@talentlink.demo` → mở `/partner/candidates` → nhập `keyword=Java`, chọn `Java` + `Spring Boot`, `minLevel=3`, `sortBy=completeness` → bấm Tìm. | Tìm thấy `Trần Gia Bảo` (hoàn thiện 90%); URL giữ đầy đủ query params GET; chia sẻ link hoặc quay lại từ chi tiết không mất bộ lọc. | Đúng mong đợi. | **PASS** |
| **E2E-11** | Đối tác xem chi tiết ứng viên Công khai & thử đổi ID Riêng tư | Bấm **Xem chi tiết hồ sơ** (`/partner/candidates/{id}`) của `Trần Gia Bảo`; sau đó sửa ID URL sang hồ sơ `DRAFT` của sinh viên khác. | Hồ sơ Công khai hiển thị đủ thông tin và **ẩn Email & SĐT**; hồ sơ Riêng tư trả **HTTP 404 Not Found**. | Đúng mong đợi. | **PASS** |

### Giai đoạn 6 — Đối tác lưu Shortlist
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-12** | Thêm Shortlist kèm ghi chú & xem trang Shortlist phân trang | Nhập ghi chú `Ứng viên Java tốt, ưu tiên vòng 1` → bấm **Thêm vào Shortlist** → mở `/partner/shortlist`. | Lưu thành công, hiện badge `Đã lưu vào Shortlist`; trang `/partner/shortlist` hiển thị đúng ứng viên kèm ghi chú riêng và phân trang. | Đúng mong đợi. | **PASS** |
| **E2E-13** | Chống thêm trùng Shortlist *(Negative)* | Gửi lại request thêm chính `profileId` của `Trần Gia Bảo` vào Shortlist. | Chặn thêm trùng (tầng Service + ràng buộc `UNIQUE(partner_user_id, profile_id)`), hiện cảnh báo tiếng Việt thân thiện, không tạo bản ghi trùng. | Đúng mong đợi. | **PASS** |

### Giai đoạn 7 — Đối tác gửi yêu cầu phỏng vấn
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-14** | Gửi yêu cầu phỏng vấn thời gian quá khứ *(Negative)* | Trên `/partner/candidates/{id}`, nhập thời gian `01/01/2020 09:00` → bấm gửi. | Báo lỗi ngay trên field Thời gian đề xuất (*"Thời gian đề xuất phỏng vấn phải sau thời điểm hiện tại"*), không lưu DB. | Đúng mong đợi. | **PASS** |
| **E2E-15** | Gửi yêu cầu phỏng vấn hợp lệ & chặn trùng đang xử lý | Nhập Vị trí `Java Backend Fresher`, Hình thức `ONLINE`, Thời gian `20/12/2026 09:30`, Ghi chú `Phỏng vấn kỹ thuật Google Meet` → bấm gửi; sau đó quay lại trang chi tiết ứng viên. | Chuyển về `/partner/interviews` hiện trạng thái **Đã gửi (`PENDING`)**; trên trang chi tiết ứng viên form bị ẩn và cảnh báo đã có yêu cầu đang xử lý; **chuông của Admin tăng +1**. | Đúng mong đợi. | **PASS** |

### Giai đoạn 8 — Admin chuyển yêu cầu phỏng vấn cho Sinh viên
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-16** | Admin mở từ chuông thông báo & chuyển cho Sinh viên (`PENDING → FORWARDED`) | Trên cửa sổ **Admin**, bấm chuông → bấm thông báo yêu cầu mới (mở `/admin/interviews?status=PENDING` và tự đánh dấu đã đọc) → nhập ghi chú `Hồ sơ phù hợp` → bấm **Chuyển cho sinh viên**. | Trạng thái chuyển sang **Đã chuyển cho sinh viên (`FORWARDED`)**; **chuông của Sinh viên `giabao.e2e@talentlink.demo` tăng +1**. | Đúng mong đợi. | **PASS** |

### Giai đoạn 9 — Sinh viên chấp nhận & Chốt lịch hẹn
| Mã TC | Tên kịch bản | Bước thực hiện & Dữ liệu nhập | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :-: |
| **E2E-17** | Sinh viên mở từ chuông & Chấp nhận chốt lịch hẹn (`FORWARDED → ACCEPTED`) | Trên cửa sổ **Sinh viên**, bấm chuông → bấm lời mời mới (mở `/me/interviews?status=FORWARDED`) → nhập lời nhắn `Em đồng ý tham gia đúng giờ` → bấm **Chấp nhận & Chốt lịch hẹn**. | Trạng thái chuyển **Đã chấp nhận (Chốt lịch hẹn)**, tự động chốt `scheduledAt = 20/12/2026 09:30`, hiển thị khung xanh **Lịch hẹn phỏng vấn đã chốt**; **chuông của Đối tác tăng +1**. | Đúng mong đợi. | **PASS** |
| **E2E-18** | Đối tác nhận thông báo chốt lịch, kiểm tra Dashboard & Đọc tất cả | 1. Trên cửa sổ **Đối tác**, bấm chuông → bấm thông báo chốt lịch → mở `/partner/interviews?status=ACCEPTED` thấy lịch hẹn `20/12/2026 09:30`; mở `/notifications` bấm **Đọc tất cả** (badge chuông về `0`).<br>2. Trên cửa sổ **Admin**, mở `/admin` thấy số liệu biểu đồ Chart.js cập nhật chính xác (hồ sơ Công khai, yêu cầu Đã chốt lịch, đăng ký mới 30 ngày). | Mọi thông báo, trạng thái, lịch hẹn chốt và biểu đồ thống kê đồng bộ chính xác 100% giữa cả 3 vai trò. | Đúng mong đợi. | **PASS** |
