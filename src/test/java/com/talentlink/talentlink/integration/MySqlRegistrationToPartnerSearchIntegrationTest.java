package com.talentlink.talentlink.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.NotificationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileReviewLogRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration Test chạy trên MySQL thật bằng Testcontainers (Task T4E7ABE):
 * Kiểm chứng toàn trình HTTP + Spring Security + Service + JPA/Hibernate + MySQL thật:
 * Đăng ký sinh viên -> Hoàn thiện hồ sơ -> Gửi duyệt -> Quản trị duyệt -> Đối tác tìm thấy.
 */
class MySqlRegistrationToPartnerSearchIntegrationTest extends AbstractMySqlTestcontainerBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ProfileSkillRepository profileSkillRepository;

    @Autowired
    private ProfileReviewLogRepository reviewLogRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PartnerCandidateSearchService partnerCandidateSearchService;

    @Test
    @DisplayName("T4E7ABE-1 (Testcontainers MySQL): Luồng đầy đủ Đăng ký -> Hoàn thiện -> Gửi duyệt -> Admin duyệt -> Đối tác tìm thấy & ẩn liên hệ")
    void fullFlow_Register_Submit_Approve_PartnerDiscoversOnRealMySql() throws Exception {
        // 0. Xác minh đang kết nối trực tiếp tới MySQL container thật (không phải H2/mock)
        assertTrue(MYSQL_CONTAINER.isRunning(), "MySQL Testcontainer phải đang chạy");
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            assertTrue(metaData.getDatabaseProductName().toLowerCase().contains("mysql"),
                    "CSDL kết nối phải là MySQL thật, thực tế: " + metaData.getDatabaseProductName());
        }

        String studentEmail = "nguyenvanan.it@talentlink.demo";
        String studentName = "Nguyễn Văn An Testcontainer";
        String studentPhone = "0987654321";

        // 1. ĐĂNG KÝ SINH VIÊN (POST /register)
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", studentName)
                        .param("email", studentEmail)
                        .param("password", "MatKhauManh@2026")
                        .param("confirmPassword", "MatKhauManh@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        User registeredUser = userRepository.findByEmailIgnoreCase(studentEmail).orElseThrow();
        assertEquals("STUDENT", registeredUser.getRole());
        assertNotEquals("MatKhauManh@2026", registeredUser.getPasswordHash());
        assertTrue(passwordEncoder.matches("MatKhauManh@2026", registeredUser.getPasswordHash()));

        Profile draftProfile = profileRepository.findByUserId(registeredUser.getId()).orElseThrow();
        Long profileId = draftProfile.getId();
        assertEquals(ProfileApprovalStatus.DRAFT.name(), draftProfile.getApprovalStatus());
        assertEquals("PRIVATE", draftProfile.getVisibility());
        assertFalse(draftProfile.isOpenToWork());

        // 2. HOÀN THIỆN HỒ SƠ (Thông tin cơ bản + Học vấn + 3 Kỹ năng + Dự án => 80% >= 60%)
        completeStudentProfileViaHttp(studentEmail, studentName, studentPhone, "Java Spring Backend Intern", "Hà Nội");

        assertEquals(3, profileSkillRepository.findByProfileId(profileId).size());

        // Trước khi gửi duyệt: Đối tác KHÔNG tìm thấy hồ sơ DRAFT và xem chi tiết bị chặn 404
        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", studentName))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy hồ sơ ứng viên công khai phù hợp")))
                .andExpect(content().string(not(containsString("/partner/candidates/" + profileId))));

        mockMvc.perform(get("/partner/candidates/{id}", profileId)
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isNotFound());

        // 3. SINH VIÊN GỬI DUYỆT (POST /me/profile/submit-approval)
        mockMvc.perform(post("/me/profile/submit-approval")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));

        Profile pendingProfile = profileRepository.findById(profileId).orElseThrow();
        assertEquals(ProfileApprovalStatus.PENDING.name(), pendingProfile.getApprovalStatus());
        assertNotNull(pendingProfile.getSubmittedAt());
        assertTrue(pendingProfile.getCompletenessScore() >= 60);

        // Hồ sơ xuất hiện trong Hàng chờ duyệt của Admin (/admin/reviews)
        mockMvc.perform(get("/admin/reviews")
                        .with(user("admin@talentlink.demo").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(studentName)));

        // Ở trạng thái Chờ duyệt (PENDING), Đối tác VẪN chưa tìm thấy
        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", studentName))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy hồ sơ ứng viên công khai phù hợp")))
                .andExpect(content().string(not(containsString("/partner/candidates/" + profileId))));

        // 4. QUẢN TRỊ VIÊN DUYỆT HỒ SƠ (POST /admin/reviews/{id}/approve)
        mockMvc.perform(post("/admin/reviews/{id}/approve", profileId)
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf())
                        .param("note", "Hồ sơ rõ ràng, đạt chuẩn công khai trên TalentLink."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reviews"));

        Profile approvedProfile = profileRepository.findById(profileId).orElseThrow();
        assertEquals(ProfileApprovalStatus.APPROVED.name(), approvedProfile.getApprovalStatus());
        assertEquals("PUBLIC", approvedProfile.getVisibility());
        assertTrue(approvedProfile.isOpenToWork());
        assertNotNull(approvedProfile.getApprovedAt());

        List<ProfileReviewLog> logs = reviewLogRepository.findByProfileIdOrderByReviewedAtDescIdDesc(profileId);
        assertFalse(logs.isEmpty());
        assertEquals(ProfileApprovalStatus.APPROVED.name(), logs.get(0).getDecision());
        assertEquals("admin@talentlink.demo", logs.get(0).getReviewerEmail());

        Page<Notification> studentNotifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(registeredUser.getId(), PageRequest.of(0, 10));
        assertTrue(studentNotifications.getContent().stream()
                .anyMatch(n -> NotificationType.PROFILE_APPROVED.name().equals(n.getType())));

        // 5. ĐỐI TÁC TÌM THẤY ỨNG VIÊN (JPA Specification SQL thật trên MySQL)
        Skill javaSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();
        Skill springSkill = skillRepository.findByNameIgnoreCase("Spring Boot").orElseThrow();

        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setKeyword("Testcontainer");
        filter.setLocation("Hà Nội");
        filter.setSkillIds(List.of(javaSkill.getId(), springSkill.getId()));
        filter.setMinLevel(4);

        Page<CandidateCardDto> foundPage = partnerCandidateSearchService.searchPublicCandidates(filter);
        assertEquals(1, foundPage.getTotalElements());
        assertEquals(profileId, foundPage.getContent().get(0).getProfileId());
        assertEquals(studentName, foundPage.getContent().get(0).getFullName());

        // Tìm qua HTTP GET /partner/candidates với bộ lọc từ khóa + địa điểm + kỹ năng
        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", "Nguyễn Văn An")
                        .param("location", "Hà Nội")
                        .param("skillIds", javaSkill.getId().toString(), springSkill.getId().toString())
                        .param("minLevel", "4"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/partner/candidates/" + profileId)))
                .andExpect(content().string(containsString(studentName)))
                .andExpect(content().string(containsString("Java Spring Backend Intern")));

        // Đối tác xem chi tiết ứng viên: hiển thị đầy đủ hồ sơ nhưng TUYỆT ĐỐI ẩn Email & Số điện thoại
        mockMvc.perform(get("/partner/candidates/{id}", profileId)
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(studentName)))
                .andExpect(content().string(containsString("Hệ thống Quản lý Kho Thông minh")))
                .andExpect(content().string(not(containsString(studentEmail))))
                .andExpect(content().string(not(containsString(studentPhone))));
    }

    @Test
    @DisplayName("T4E7ABE-2 (Testcontainers MySQL): Từ chối kèm lý do -> ẩn khỏi Đối tác -> Sinh viên gửi lại -> Admin duyệt -> Đối tác tìm thấy")
    void rejectThenResubmitThenApprove_PartnerDiscoversAfterApprovalOnRealMySql() throws Exception {
        String studentEmail = "tranthibinh.it@talentlink.demo";
        String studentName = "Trần Thị Bình ResubmitIT";
        String studentPhone = "0912345678";

        // 1. Đăng ký + hoàn thiện + gửi duyệt
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", studentName)
                        .param("email", studentEmail)
                        .param("password", "MatKhauManh@2026")
                        .param("confirmPassword", "MatKhauManh@2026"))
                .andExpect(status().is3xxRedirection());

        User student = userRepository.findByEmailIgnoreCase(studentEmail).orElseThrow();
        Long profileId = profileRepository.findByUserId(student.getId()).orElseThrow().getId();

        completeStudentProfileViaHttp(studentEmail, studentName, studentPhone, "Backend Java Fresher", "Đà Nẵng");

        mockMvc.perform(post("/me/profile/submit-approval")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // 2. Admin TỪ CHỐI kèm lý do
        String rejectReason = "Cần bổ sung thêm chi tiết kết quả đạt được trong dự án thực tế.";
        mockMvc.perform(post("/admin/reviews/{id}/reject", profileId)
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", rejectReason))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reviews"));

        Profile rejectedProfile = profileRepository.findById(profileId).orElseThrow();
        assertEquals(ProfileApprovalStatus.REJECTED.name(), rejectedProfile.getApprovalStatus());
        assertEquals(rejectReason, rejectedProfile.getRejectionReason());
        assertEquals("PRIVATE", rejectedProfile.getVisibility());

        // Đối tác KHÔNG tìm thấy hồ sơ bị từ chối
        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", studentName))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy hồ sơ ứng viên công khai phù hợp")))
                .andExpect(content().string(not(containsString("/partner/candidates/" + profileId))));

        mockMvc.perform(get("/partner/candidates/{id}", profileId)
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isNotFound());

        // 3. Sinh viên chỉnh sửa & gửi duyệt lại (REJECTED -> PENDING)
        mockMvc.perform(post("/me/profile/submit-approval")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));

        assertEquals(ProfileApprovalStatus.PENDING.name(),
                profileRepository.findById(profileId).orElseThrow().getApprovalStatus());

        // 4. Admin duyệt lần 2 (PENDING -> APPROVED) -> Đối tác tìm thấy ngay
        mockMvc.perform(post("/admin/reviews/{id}/approve", profileId)
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf())
                        .param("note", "Đã bổ sung đầy đủ thông tin, phê duyệt công khai."))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", studentName)
                        .param("location", "Đà Nẵng"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/partner/candidates/" + profileId)))
                .andExpect(content().string(containsString(studentName)));
    }

    private void completeStudentProfileViaHttp(
            String studentEmail,
            String studentName,
            String studentPhone,
            String desiredPosition,
            String desiredLocation) throws Exception {

        // 1. Thông tin cơ bản (25%)
        mockMvc.perform(post("/me/profile")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf())
                        .param("fullName", studentName)
                        .param("dateOfBirth", "2004-06-15")
                        .param("phone", studentPhone)
                        .param("desiredPosition", desiredPosition)
                        .param("desiredLocation", desiredLocation)
                        .param("bio", "Sinh viên năm cuối chuyên ngành Kỹ thuật Phần mềm, đam mê xây dựng hệ thống Java Spring Boot hiệu năng cao."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));

        // 2. Học vấn (15%)
        mockMvc.perform(post("/me/educations")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf())
                        .param("schoolName", "Đại học Bách Khoa Hà Nội")
                        .param("major", "Khoa học Máy tính")
                        .param("degree", "Kỹ sư")
                        .param("startDate", "2022-09-01")
                        .param("endDate", "2026-06-30")
                        .param("gpa", "3.65")
                        .param("description", "Đạt học bổng khuyến khích học tập loại Giỏi."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));

        // 3. Thêm 3 kỹ năng từ bảng skills đã seed trên MySQL (20%)
        Skill javaSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();
        Skill springSkill = skillRepository.findByNameIgnoreCase("Spring Boot").orElseThrow();
        Skill mysqlSkill = skillRepository.findByNameIgnoreCase("MySQL").orElseThrow();

        addSkillViaHttp(studentEmail, javaSkill.getId(), 5);
        addSkillViaHttp(studentEmail, springSkill.getId(), 4);
        addSkillViaHttp(studentEmail, mysqlSkill.getId(), 4);

        // 4. Dự án cá nhân (20%) => Tổng hoàn thiện 80% (>= 60% và >= 3 kỹ năng)
        mockMvc.perform(post("/me/projects")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf())
                        .param("projectName", "Hệ thống Quản lý Kho Thông minh")
                        .param("roleInProject", "Backend Developer")
                        .param("techStack", "Java 17, Spring Boot, MySQL, Flyway, Docker")
                        .param("githubUrl", "https://github.com/talentlink-demo/smart-warehouse")
                        .param("demoUrl", "https://smart-warehouse.demo.talentlink.vn")
                        .param("description", "Xây dựng API và giao diện quản lý nhập xuất tồn kho thời gian thực với kiểm thử tích hợp Testcontainers."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));
    }

    private void addSkillViaHttp(String studentEmail, Long skillId, int level) throws Exception {
        mockMvc.perform(post("/me/skills")
                        .with(user(studentEmail).roles("STUDENT"))
                        .with(csrf())
                        .param("skillId", skillId.toString())
                        .param("proficiencyLevel", String.valueOf(level)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/profile"));
    }
}
