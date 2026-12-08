# Công thức tính Mức hoàn thiện Hồ sơ Sinh viên (`T4E7AAD`)

- **Mã Task LMS**: `T4E7AAD` — *Mức hoàn thiện hồ sơ*
- **Lớp cài đặt công thức**: `com.talentlink.talentlink.service.ProfileCompletenessService`
- **Unit Test công thức**: `com.talentlink.talentlink.service.ProfileCompletenessServiceTest`

---

## 1. Bảng trọng số từng phần (Tổng = 100%)

Mức hoàn thiện hồ sơ được tính theo **tổng trọng số của 6 phần** trên trang `/me/profile`, với giá trị từ **0% đến 100%**:

| STT | Hạng mục hồ sơ | Trọng số tối đa | Điều kiện đạt điểm | Anchor điều hướng nhanh trên `/me/profile` |
| :---: | :--- | :---: | :--- | :--- |
| 1 | **Thông tin cơ bản** | **25%** | Điền đầy đủ cả 6 trường: Họ tên (`fullName`), Ngày sinh (`dateOfBirth`), Số điện thoại (`phone`), Vị trí mong muốn (`headline`), Nơi làm việc mong muốn (`location`), Giới thiệu bản thân (`bio`). | `#section-basic-info` |
| 2 | **Ảnh đại diện** | **10%** | Đã tải lên ảnh đại diện (`avatarUrl` khác rỗng). | `#section-avatar` |
| 3 | **Quá trình học vấn** | **15%** | Có tối thiểu **1 mục học vấn** (`educations.size() >= 1`). | `#section-educations` |
| 4 | **Kỹ năng chuyên môn** | **20%** | Có từ **3 kỹ năng trở lên** đạt trọn **20%**.<br>Có **1 – 2 kỹ năng** đạt bán phần **10%** (vẫn liệt kê trong danh sách cần bổ sung để nhận nốt `+10%`). | `#section-skills` |
| 5 | **Dự án cá nhân** | **20%** | Có tối thiểu **1 dự án cá nhân** (`projects.size() >= 1`). | `#section-projects` |
| 6 | **Chứng chỉ & Minh chứng** | **10%** | Có tối thiểu **1 chứng chỉ** (`certificates.size() >= 1`). | `#section-certificates` |
| | **TỔNG CỘNG** | **100%** | | |

---

## 2. Phân loại trạng thái thanh tiến độ (Progress Bar)

| Mức phần trăm | Nhãn trạng thái hiển thị | Màu thanh tiến độ |
| :---: | :--- | :--- |
| `0% – 39%` | Hồ sơ còn thiếu nhiều thông tin | Đỏ (`bg-danger`) |
| `40% – 79%` | Hồ sơ đang hoàn thiện dần | Vàng (`bg-warning`) |
| `80% – 99%` | Hồ sơ khá hoàn thiện — sắp đạt 100% | Xanh dương (`bg-info`) |
| `100%` | Hồ sơ đã hoàn thiện 100% (Sẵn sàng gửi duyệt) | Xanh lá (`bg-success`) |

---

## 3. Ví dụ minh họa tính điểm

1. **Sinh viên mới đăng ký** (chỉ có Họ tên, chưa điền ngày sinh/SĐT/vị trí/bio, chưa có avatar, học vấn, kỹ năng, dự án, chứng chỉ):
   - Điểm = `0 + 0 + 0 + 0 + 0 + 0 = 0%` (hiển thị 6 phần còn thiếu, bấm vào từng mục sẽ cuộn thẳng đến khối cần nhập và focus vào ô nhập liệu).
2. **Sinh viên đã điền đủ Thông tin cơ bản (25%), tải Ảnh đại diện (10%), có 1 Học vấn (15%) và 2 Kỹ năng (10%)**:
   - Điểm = `25 + 10 + 15 + 10 = 60%`.
   - Danh sách phần còn thiếu:
     - Kỹ năng chuyên môn (`+10%` còn lại — hiện có 2/3 kỹ năng) -> bấm mở `#section-skills`
     - Dự án cá nhân (`+20%`) -> bấm mở `#section-projects`
     - Chứng chỉ (`+10%`) -> bấm mở `#section-certificates`
3. **Sinh viên hoàn thiện đủ cả 6 phần** (đủ 6 trường cơ bản + avatar + >= 1 học vấn + >= 3 kỹ năng + >= 1 dự án + >= 1 chứng chỉ):
   - Điểm = `25 + 10 + 15 + 20 + 20 + 10 = 100%`, danh sách phần còn thiếu rỗng.
