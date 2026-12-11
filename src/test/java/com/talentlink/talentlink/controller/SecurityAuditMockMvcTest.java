package com.talentlink.talentlink.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.talentlink.talentlink.config.CustomAuthenticationFailureHandler;
import com.talentlink.talentlink.config.RoleBasedAuthenticationSuccessHandler;
import com.talentlink.talentlink.config.SecurityConfig;
import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.MyProfileUpdateDto;
import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.AdminReviewService;
import com.talentlink.talentlink.service.AvatarService;
import com.talentlink.talentlink.service.CertificateService;
import com.talentlink.talentlink.service.CustomUserDetailsService;
import com.talentlink.talentlink.service.EducationService;
import com.talentlink.talentlink.service.InterviewWorkflowService;
import com.talentlink.talentlink.service.MyProfileService;
import com.talentlink.talentlink.service.MySkillService;
import com.talentlink.talentlink.service.NotificationService;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import com.talentlink.talentlink.service.PartnerInterviewService;
import com.talentlink.talentlink.service.PartnerShortlistService;
import com.talentlink.talentlink.service.ProfileCompletenessService;
import com.talentlink.talentlink.service.ProfilePreviewService;
import com.talentlink.talentlink.service.ProfileWorkflowService;
import com.talentlink.talentlink.service.ProjectService;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MultipartFile;

/**
 * Bộ kiểm thử MockMvc rà soát 5 hạng mục bảo mật trọng yếu (Task T4E7AB8 — docs/security.md):
 * 1. Truy cập chéo bằng đổi ID trên URL (IDOR -> 403 / 404).
 * 2. Form POST thiếu CSRF token (-> 403).
 * 3. Tải lên file độc hại (sai đuôi, sai Content-Type, giả mạo Magic Bytes -> bị từ chối).
 * 4. Chống lộ thông tin liên hệ (Email / SĐT) trên các trang Đối tác và Xem trước.
 * 5. Chống XSS khi hiển thị dữ liệu người dùng nhập (HTML-escaped bằng th:text, chặn javascript: URL).
 */
@WebMvcTest(controllers = {
        MyProfileController.class,
        PartnerCandidateController.class,
        PartnerShortlistController.class,
        PartnerInterviewController.class,
        AdminInterviewController.class,
        StudentInterviewController.class,
        NotificationController.class,
        ErrorPageController.class
})
@Import({
        SecurityConfig.class,
        RoleBasedAuthenticationSuccessHandler.class,
        CustomAuthenticationFailureHandler.class,
        GlobalExceptionHandler.class,
        NotificationModelAdvice.class
})
class SecurityAuditMockMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    private AvatarService realAvatarValidator;
    private CertificateService realCertificateValidator;

    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private MyProfileService myProfileService;
    @MockitoBean private EducationService educationService;
    @MockitoBean private MySkillService mySkillService;
    @MockitoBean private ProjectService projectService;
    @MockitoBean private CertificateService certificateService;
    @MockitoBean private AvatarService avatarService;
    @MockitoBean private ProfilePreviewService profilePreviewService;
    @MockitoBean private ProfileCompletenessService profileCompletenessService;
    @MockitoBean private ProfileWorkflowService profileWorkflowService;
    @MockitoBean private AdminReviewService adminReviewService;
    @MockitoBean private PartnerCandidateSearchService partnerCandidateSearchService;
    @MockitoBean private PartnerShortlistService partnerShortlistService;
    @MockitoBean private PartnerInterviewService partnerInterviewService;
    @MockitoBean private InterviewWorkflowService interviewWorkflowService;
    @MockitoBean private NotificationService notificationService;

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ProfileRepository profileRepository;
    @MockitoBean private EducationRepository educationRepository;
    @MockitoBean private SkillRepository skillRepository;
    @MockitoBean private ProfileSkillRepository profileSkillRepository;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        this.realAvatarValidator = new AvatarService(null, null, "/tmp/talentlink-sec-avatars");
        this.realCertificateValidator = new CertificateService(null, null, null, null, "/tmp/talentlink-sec-certs");

        User mockStudent = new User();
        mockStudent.setId(1L);
        mockStudent.setEmail("student01@talentlink.demo");
        mockStudent.setFullName("Sinh Viên 01");
        mockStudent.setPhone("0987654321");
        mockStudent.setRole("STUDENT");

        Profile mockProfile = new Profile();
        mockProfile.setId(1L);
        mockProfile.setUserId(1L);
        mockProfile.setVisibility("PRIVATE");
        mockProfile.setApprovalStatus("DRAFT");

        when(myProfileService.getCurrentUser(anyString())).thenReturn(mockStudent);
        when(myProfileService.getOrCreateMyProfile(anyString())).thenReturn(mockProfile);
        when(myProfileService.buildFormDto(anyString())).thenReturn(new MyProfileUpdateDto());
        when(educationService.listMyEducations(anyString())).thenReturn(Collections.emptyList());
        when(mySkillService.getMySkillsGroupedByCategory(anyString())).thenReturn(Collections.emptyMap());
        when(mySkillService.listAvailableCatalogSkills()).thenReturn(Collections.emptyList());
        when(mySkillService.getMySelectedSkillIds(anyString())).thenReturn(Collections.emptySet());
        when(projectService.listMyProjects(anyString())).thenReturn(Collections.emptyList());
        when(certificateService.listMyCertificates(anyString())).thenReturn(Collections.emptyList());
        when(avatarService.extractInitialFromName(any())).thenReturn("S");
        when(adminReviewService.listReviewHistory(any())).thenReturn(Collections.emptyList());
        when(profileCompletenessService.calculate(any(), any(), anyInt(), anyInt(), anyInt(), anyInt()))
                .thenReturn(new ProfileCompletenessDto(50, "Đang hoàn thiện", "bg-warning", 3, 6, List.of()));
        when(partnerShortlistService.getShortlistMapForProfiles(anyString(), any())).thenReturn(Collections.emptyMap());
        when(partnerShortlistService.findShortlistItem(anyString(), any())).thenReturn(Optional.empty());
        when(partnerShortlistService.countMyShortlist(anyString())).thenReturn(0L);
        when(partnerInterviewService.findActiveRequest(anyString(), any())).thenReturn(Optional.empty());
        when(partnerInterviewService.countMyRequests(anyString())).thenReturn(0L);
        when(notificationService.countUnreadByEmail(anyString())).thenReturn(0L);
        when(notificationService.countAllByEmail(anyString())).thenReturn(0L);
    }

    @Test
    @DisplayName("SEC-01 (IDOR): Sinh viên đổi ID trên URL để sửa/xóa Học vấn & Dự án của người khác bị chặn 403")
    void sec01_IdorCrossUserEducationEditAndDeleteBlocked403() throws Exception {
        when(educationService.getMyEducationDtoForEdit(999L, "student01@talentlink.demo"))
                .thenThrow(new ForbiddenOperationException("Bạn không có quyền truy cập học vấn của người khác!"));
        doThrow(new ForbiddenOperationException("Bạn không có quyền xóa học vấn của người khác!"))
                .when(educationService).deleteEducation(999L, "student01@talentlink.demo");
        doThrow(new ForbiddenOperationException("Bạn không có quyền xóa dự án của người khác!"))
                .when(projectService).deleteProject(999L, "student01@talentlink.demo");

        mockMvc.perform(get("/me/educations/999/edit")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));

        mockMvc.perform(post("/me/educations/999/delete")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));

        mockMvc.perform(post("/me/projects/999/delete")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @DisplayName("SEC-02 (IDOR): Đổi ID trên URL để phản hồi phỏng vấn hoặc mở thông báo của người khác bị chặn 403")
    void sec02_IdorCrossUserInterviewAndNotificationBlocked403() throws Exception {
        when(interviewWorkflowService.acceptByStudent(eq("student01@talentlink.demo"), eq(888L), any()))
                .thenThrow(new ForbiddenOperationException("Không có quyền phản hồi yêu cầu phỏng vấn của sinh viên khác!"));
        when(partnerInterviewService.cancelMyPendingRequest("partner1@talentlink.demo", 777L))
                .thenThrow(new ForbiddenOperationException("Không có quyền hủy yêu cầu phỏng vấn của Đối tác khác!"));
        when(notificationService.openAndMarkAsRead("student01@talentlink.demo", 666L))
                .thenThrow(new ForbiddenOperationException("Không có quyền xem thông báo của người dùng khác!"));

        mockMvc.perform(post("/me/interviews/888/accept")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));

        mockMvc.perform(post("/partner/interviews/777/cancel")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));

        mockMvc.perform(get("/notifications/666/open")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @DisplayName("SEC-03 (IDOR): Đối tác đổi ID trên URL để xem hồ sơ không Công khai (DRAFT/PRIVATE) bị chặn 404")
    void sec03_PartnerAccessingNonPublicProfileByIdReturns404() throws Exception {
        when(partnerCandidateSearchService.getPublicCandidateDetail(777L))
                .thenThrow(new ResourceNotFoundException("Hồ sơ ứng viên công khai", 777L));

        mockMvc.perform(get("/partner/candidates/777")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("SEC-04 (CSRF): Mọi form POST thiếu CSRF token đều bị chặn 403 và không gọi tầng Service")
    void sec04_PostFormsWithoutCsrfTokenAreBlocked403() throws Exception {
        mockMvc.perform(post("/me/profile")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .param("fullName", "Hacker"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/partner/shortlist/add")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("profileId", "10"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/partner/candidates/10/interview-request")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("positionTitle", "Java"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/interviews/5/forward")
                        .with(user("admin@talentlink.demo").roles("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/notifications/read-all")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden());

        verify(myProfileService, never()).updateMyProfile(anyString(), any());
        verify(partnerShortlistService, never()).addToShortlist(anyString(), any(), any());
        verify(partnerInterviewService, never()).createInterviewRequest(anyString(), any(), any());
        verify(interviewWorkflowService, never()).forwardToStudent(anyString(), any(), any());
        verify(notificationService, never()).markAllAsRead(anyString());
    }

    @Test
    @DisplayName("SEC-05 (Malicious File Upload): Chặn tải lên .php, .svg và file script đổi đuôi giả mạo .png/.pdf (Magic Bytes)")
    void sec05_MaliciousFileUploadBlockedByExtensionContentTypeAndMagicBytes() throws Exception {
        // Ủy quyền validate sang đúng logic thật của AvatarService & CertificateService
        when(avatarService.validateAvatarFile(any(MultipartFile.class)))
                .thenAnswer(inv -> realAvatarValidator.validateAvatarFile(inv.getArgument(0)));
        when(certificateService.validateEvidenceFile(any(MultipartFile.class)))
                .thenAnswer(inv -> realCertificateValidator.validateEvidenceFile(inv.getArgument(0)));

        // 1. Tải file thực thi .php làm ảnh đại diện -> bị từ chối
        MockMultipartFile phpShell = new MockMultipartFile(
                "avatarFile", "shell.php", "application/x-php", "<?php echo 1; ?>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/me/profile/avatar")
                        .file(phpShell)
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("me/profile"))
                .andExpect(model().attributeExists("avatarError"));

        // 2. Tải file script giả mạo đổi đuôi .png + giả Content-Type image/png -> bị chặn bởi Magic Bytes
        MockMultipartFile disguisedPng = new MockMultipartFile(
                "avatarFile", "evil.png", "image/png", "<?php system($_GET['cmd']); ?>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/me/profile/avatar")
                        .file(disguisedPng)
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("me/profile"))
                .andExpect(model().attributeExists("avatarError"));

        // 3. Tải file HTML/XSS giả mạo đuôi .pdf vào chứng chỉ -> bị chặn bởi Magic Bytes
        MockMultipartFile disguisedPdf = new MockMultipartFile(
                "evidenceFile", "xss.pdf", "application/pdf", "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/me/certificates")
                        .file(disguisedPdf)
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf())
                        .param("certificateName", "Fake Cert")
                        .param("issuingOrganization", "Org")
                        .param("issueDate", "2025-01-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("me/profile"))
                .andExpect(model().attributeHasFieldErrors("certificateDto", "evidenceFile"));

        verify(avatarService, never()).updateMyAvatar(anyString(), any());
        verify(certificateService, never()).createCertificate(anyString(), any());
    }

    @Test
    @DisplayName("SEC-06 (Contact Leak): Tuyệt đối không lộ Email & Số điện thoại sinh viên trên trang Đối tác và Xem trước")
    void sec06_ContactInfoLeakagePreventedOnPartnerAndPreviewPages() throws Exception {
        // Kiểm tra cấu trúc DTO không tồn tại thuộc tính email / phone
        for (Class<?> dtoClass : List.of(ProfilePreviewDto.class, CandidateCardDto.class, ShortlistCardDto.class)) {
            List<String> fieldNames = Arrays.stream(dtoClass.getDeclaredFields()).map(Field::getName).toList();
            assertFalse(fieldNames.contains("email"), dtoClass.getSimpleName() + " không được chứa trường email");
            assertFalse(fieldNames.contains("phone"), dtoClass.getSimpleName() + " không được chứa trường phone");
        }

        ProfilePreviewDto preview = new ProfilePreviewDto(
                10L, "Trần Minh Bảo Mật", null, "M", LocalDate.of(2004, 1, 1),
                "Java Backend Fresher", "Hà Nội", "Hồ sơ công khai chuẩn.", 1,
                "PUBLIC", true, "APPROVED",
                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList());

        when(partnerCandidateSearchService.getPublicCandidateDetail(10L)).thenReturn(preview);
        when(profilePreviewService.getMyProfilePreview("student01@talentlink.demo")).thenReturn(preview);

        // Trang chi tiết ứng viên cho Đối tác
        mockMvc.perform(get("/partner/candidates/10")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("student01@talentlink.demo"))))
                .andExpect(content().string(not(containsString("0987654321"))));

        // Trang Xem trước hồ sơ của Sinh viên
        mockMvc.perform(get("/me/profile/preview")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("student01@talentlink.demo"))))
                .andExpect(content().string(not(containsString("0987654321"))));
    }

    @Test
    @DisplayName("SEC-07 (XSS): Nội dung chứa <script>/onerror do người dùng nhập bị HTML-escape qua th:text và chặn javascript: URL")
    void sec07_XssPayloadsInUserContentAreHtmlEscaped() throws Exception {
        String xssScript = "<script>alert('xss')</script>";
        String xssImg = "<img src=x onerror=alert(1)>";

        ProfilePreviewDto xssPreview = new ProfilePreviewDto(
                10L, "Ứng viên " + xssScript, null, "U", LocalDate.of(2004, 1, 1),
                "Dev " + xssImg, "Hà Nội", "Bio chứa " + xssScript, 1,
                "PUBLIC", true, "APPROVED",
                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList());

        when(partnerCandidateSearchService.getPublicCandidateDetail(10L)).thenReturn(xssPreview);

        // 1. Render trang chi tiết ứng viên -> payload XSS bị escape hoàn toàn, không tồn tại thẻ <script> thô
        mockMvc.perform(get("/partner/candidates/10")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(xssScript))))
                .andExpect(content().string(not(containsString(xssImg))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")));

        // 2. Render danh sách thông báo chứa payload XSS -> bị HTML-escape hoàn toàn
        Notification xssNotif = new Notification();
        xssNotif.setId(1L);
        xssNotif.setUserId(1L);
        xssNotif.setType("PROFILE_REJECTED");
        xssNotif.setTitle("Thông báo " + xssScript);
        xssNotif.setMessage("Nội dung " + xssImg);
        xssNotif.setTargetUrl("/me/profile");
        xssNotif.setRead(false);
        xssNotif.setCreatedAt(LocalDateTime.of(2026, 12, 8, 19, 15));

        when(notificationService.listNotifications("student01@talentlink.demo", false, 0, 10))
                .thenReturn(new PageImpl<>(List.of(xssNotif)));

        mockMvc.perform(get("/notifications")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(xssScript))))
                .andExpect(content().string(not(containsString(xssImg))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")));

        // 3. Chặn URL độc hại javascript:alert(1) trong form Dự án cá nhân
        mockMvc.perform(post("/me/projects")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf())
                        .param("projectName", "TalentLink")
                        .param("roleInProject", "Dev")
                        .param("techStack", "Java")
                        .param("githubUrl", "javascript:alert(1)")
                        .param("demoUrl", "javascript:alert(2)")
                        .param("description", "Mô tả dự án kiểm thử bảo mật"))
                .andExpect(status().isOk())
                .andExpect(view().name("me/profile"))
                .andExpect(model().attributeHasFieldErrors("projectDto", "githubUrl", "demoUrl"));
    }
}
