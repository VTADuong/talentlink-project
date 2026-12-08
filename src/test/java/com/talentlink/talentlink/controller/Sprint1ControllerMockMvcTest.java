package com.talentlink.talentlink.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.talentlink.talentlink.config.CustomAuthenticationFailureHandler;
import com.talentlink.talentlink.config.RoleBasedAuthenticationSuccessHandler;
import com.talentlink.talentlink.config.SecurityConfig;
import com.talentlink.talentlink.dto.AddProfileSkillDto;
import com.talentlink.talentlink.dto.AdminDashboardStatsDto;
import com.talentlink.talentlink.dto.CertificateDto;
import com.talentlink.talentlink.dto.EducationDto;
import com.talentlink.talentlink.dto.InterviewWorkflowViewDto;
import com.talentlink.talentlink.dto.MyProfileUpdateDto;
import com.talentlink.talentlink.dto.PartnerCompanyDto;
import com.talentlink.talentlink.dto.PartnerInterviewViewDto;
import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.dto.ProfileCompletenessDto.MissingSectionItem;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.ProjectDto;
import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.dto.StudentRegisterDto;
import com.talentlink.talentlink.dto.StudentRegistrationValidator;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.Certificate;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.Project;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.AdminDashboardService;
import com.talentlink.talentlink.service.AdminReviewService;
import com.talentlink.talentlink.service.AvatarService;
import com.talentlink.talentlink.service.CertificateService;
import com.talentlink.talentlink.service.CustomUserDetailsService;
import com.talentlink.talentlink.service.CustomUserPrincipal;
import com.talentlink.talentlink.service.EducationService;
import com.talentlink.talentlink.service.InterviewWorkflowService;
import com.talentlink.talentlink.service.MyProfileService;
import com.talentlink.talentlink.service.MySkillService;
import com.talentlink.talentlink.service.NotificationService;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import com.talentlink.talentlink.service.PartnerCompanyService;
import com.talentlink.talentlink.service.PartnerInterviewService;
import com.talentlink.talentlink.service.PartnerShortlistService;
import com.talentlink.talentlink.service.PasswordService;
import com.talentlink.talentlink.service.ProfileCompletenessService;
import com.talentlink.talentlink.service.ProfilePreviewService;
import com.talentlink.talentlink.service.ProfileWorkflowService;
import com.talentlink.talentlink.service.ProjectService;
import com.talentlink.talentlink.service.StudentRegistrationService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.WebApplicationContext;

/**
 * Kiểm thử Controller & Bảo mật bằng MockMvc (Task T4E7AAA):
 * - Đăng nhập (thành công theo vai trò, thất bại do sai mật khẩu hoặc tài khoản
 * bị khóa).
 * - Phân quyền URL (/admin/** chỉ ADMIN, /partner/** chỉ PARTNER, /me/** chỉ
 * STUDENT).
 * - Form lỗi validate (Đăng ký sinh viên, Hồ sơ cá nhân, Học vấn ngày bắt đầu >
 * ngày kết thúc, thiếu CSRF).
 */
@WebMvcTest(controllers = {
                AuthController.class,
                PasswordController.class,
                RoleHomeController.class,
                MyProfileController.class,
                AdminReviewController.class,
                AdminInterviewController.class,
                StudentInterviewController.class,
                PartnerCompanyController.class,
                PartnerCandidateController.class,
                PartnerShortlistController.class,
                PartnerInterviewController.class,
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
class Sprint1ControllerMockMvcTest {

        @Autowired
        private WebApplicationContext context;

        @Autowired
        private PasswordEncoder passwordEncoder;

        private MockMvc mockMvc;

        @MockitoBean
        private CustomUserDetailsService userDetailsService;

        @MockitoBean
        private StudentRegistrationService registrationService;

        @MockitoBean
        private StudentRegistrationValidator registrationValidator;

        @MockitoBean
        private MyProfileService myProfileService;

        @MockitoBean
        private EducationService educationService;

        @MockitoBean
        private MySkillService mySkillService;

        @MockitoBean
        private ProjectService projectService;

        @MockitoBean
        private CertificateService certificateService;

        @MockitoBean
        private AvatarService avatarService;

        @MockitoBean
        private PasswordService passwordService;

        @MockitoBean
        private ProfilePreviewService profilePreviewService;

        @MockitoBean
        private ProfileCompletenessService profileCompletenessService;

        @MockitoBean
        private ProfileWorkflowService profileWorkflowService;

        @MockitoBean
        private AdminReviewService adminReviewService;

        @MockitoBean
        private AdminDashboardService adminDashboardService;

        @MockitoBean
        private PartnerCompanyService partnerCompanyService;

        @MockitoBean
        private PartnerCandidateSearchService partnerCandidateSearchService;

        @MockitoBean
        private PartnerShortlistService partnerShortlistService;

        @MockitoBean
        private PartnerInterviewService partnerInterviewService;

        @MockitoBean
        private InterviewWorkflowService interviewWorkflowService;

        @MockitoBean
        private NotificationService notificationService;

        @MockitoBean
        private UserRepository userRepository;

        @MockitoBean
        private ProfileRepository profileRepository;

        @MockitoBean
        private EducationRepository educationRepository;

        @MockitoBean
        private SkillRepository skillRepository;

        @MockitoBean
        private ProfileSkillRepository profileSkillRepository;

        @BeforeEach
        void setUp() {
                this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                                .apply(springSecurity())
                                .build();

                User mockUser = new User();
                mockUser.setId(1L);
                mockUser.setEmail("student01@talentlink.demo");
                mockUser.setFullName("Sinh Viên Demo 01");
                mockUser.setRole("STUDENT");

                Profile mockProfile = new Profile();
                mockProfile.setId(1L);
                mockProfile.setUserId(1L);
                mockProfile.setVisibility("PRIVATE");
                mockProfile.setOpenToWork(false);

                when(myProfileService.getCurrentUser(anyString())).thenReturn(mockUser);
                when(myProfileService.getOrCreateMyProfile(anyString())).thenReturn(mockProfile);
                when(myProfileService.buildFormDto(anyString())).thenReturn(new MyProfileUpdateDto());
                when(educationService.listMyEducations(anyString())).thenReturn(Collections.emptyList());
                when(mySkillService.getMySkillsGroupedByCategory(anyString())).thenReturn(Collections.emptyMap());
                when(mySkillService.listAvailableCatalogSkills()).thenReturn(Collections.emptyList());
                when(mySkillService.getMySelectedSkillIds(anyString())).thenReturn(Collections.emptySet());
                when(projectService.listMyProjects(anyString())).thenReturn(Collections.emptyList());
                when(certificateService.listMyCertificates(anyString())).thenReturn(Collections.emptyList());
                when(avatarService.extractInitialFromName(any())).thenReturn("D");
                when(adminReviewService.listReviewHistory(any())).thenReturn(Collections.emptyList());
                when(partnerShortlistService.getShortlistMapForProfiles(anyString(), any()))
                                .thenReturn(Collections.emptyMap());
                when(partnerShortlistService.findShortlistItem(anyString(), any())).thenReturn(Optional.empty());
                when(partnerShortlistService.countMyShortlist(anyString())).thenReturn(0L);
                when(partnerInterviewService.findActiveRequest(anyString(), any())).thenReturn(Optional.empty());
                when(partnerInterviewService.countMyRequests(anyString())).thenReturn(0L);
                when(partnerInterviewService.countMyRequestsByStatus(anyString(), any())).thenReturn(0L);
                when(interviewWorkflowService.countAllForAdmin()).thenReturn(0L);
                when(interviewWorkflowService.countByStatusForAdmin(any())).thenReturn(0L);
                when(interviewWorkflowService.countVisibleForStudent(anyString())).thenReturn(0L);
                when(interviewWorkflowService.countForStudentByStatus(anyString(), any())).thenReturn(0L);
                when(notificationService.countUnreadByEmail(anyString())).thenReturn(0L);
                when(notificationService.countAllByEmail(anyString())).thenReturn(0L);
                when(adminDashboardService.getDashboardStats()).thenReturn(AdminDashboardStatsDto.empty());
                when(profileCompletenessService.calculate(any(), any(), anyInt(), anyInt(), anyInt(), anyInt()))
                                .thenReturn(new ProfileCompletenessDto(
                                                40,
                                                "Hồ sơ đang hoàn thiện dần",
                                                "bg-warning",
                                                2,
                                                6,
                                                List.of(new MissingSectionItem("Dự án cá nhân",
                                                                "Thêm tối thiểu 1 dự án", 20, "section-projects"))));
        }

        @Test
        @DisplayName("17. Đăng nhập thành công với tài khoản STUDENT -> Chuyển hướng về /me/dashboard")
        void login_ValidStudentCredentials_RedirectsToStudentDashboard() throws Exception {
                User student = new User();
                student.setId(1L);
                student.setEmail("student01@talentlink.demo");
                student.setFullName("Sinh Viên 01");
                student.setPasswordHash(passwordEncoder.encode("123456aA@"));
                student.setRole("STUDENT");
                student.setLocked(false);

                when(userDetailsService.loadUserByUsername("student01@talentlink.demo"))
                                .thenReturn(new CustomUserPrincipal(student));

                mockMvc.perform(formLogin("/login")
                                .user("email", "student01@talentlink.demo")
                                .password("password", "123456aA@"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/dashboard"));
        }

        @Test
        @DisplayName("18. Đăng nhập thất bại (Trường hợp lỗi): Tài khoản bị khóa không đăng nhập được và báo lỗi")
        void login_LockedAccount_RedirectsToLoginError() throws Exception {
                User lockedStudent = new User();
                lockedStudent.setId(5L);
                lockedStudent.setEmail("locked@talentlink.demo");
                lockedStudent.setFullName("Sinh Viên Bị Khóa");
                lockedStudent.setPasswordHash(passwordEncoder.encode("123456aA@"));
                lockedStudent.setRole("STUDENT");
                lockedStudent.setLocked(true);
                lockedStudent.setLockedReason("Vi phạm quy định hệ thống");

                when(userDetailsService.loadUserByUsername("locked@talentlink.demo"))
                                .thenReturn(new CustomUserPrincipal(lockedStudent));

                mockMvc.perform(formLogin("/login")
                                .user("email", "locked@talentlink.demo")
                                .password("password", "123456aA@"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login?locked"));
        }

        @Test
        @DisplayName("19. Đăng nhập thất bại (Trường hợp lỗi): Sai mật khẩu chuyển hướng về /login?error")
        void login_WrongPassword_RedirectsToLoginError() throws Exception {
                when(userDetailsService.loadUserByUsername("unknown@talentlink.demo"))
                                .thenThrow(new UsernameNotFoundException("Không tìm thấy tài khoản"));

                mockMvc.perform(formLogin("/login")
                                .user("email", "unknown@talentlink.demo")
                                .password("password", "WrongPass!"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login?error"));
        }

        @Test
        @DisplayName("20. Phân quyền URL: Chưa đăng nhập truy cập /me/profile bị chuyển hướng về trang /login")
        void urlAuthorization_AnonymousUserAccessingStudentProfile_RedirectsToLogin() throws Exception {
                mockMvc.perform(get("/me/profile"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("21. Phân quyền URL (Trường hợp lỗi 403): STUDENT truy cập /admin/dashboard hoặc /partner/dashboard bị chặn 403")
        void urlAuthorization_StudentAccessingAdminOrPartnerUrl_Returns403Forbidden() throws Exception {
                mockMvc.perform(get("/admin/dashboard")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));

                mockMvc.perform(get("/partner/dashboard")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("22. Phân quyền URL: ADMIN truy cập /admin/dashboard thành công (200) nhưng vào /me/profile bị chặn 403")
        void urlAuthorization_AdminRoleBoundaries_AllowsAdminAndBlocksStudentUrl() throws Exception {
                mockMvc.perform(get("/admin/dashboard")
                                .with(user("admin@talentlink.demo").roles("ADMIN")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("dashboard/admin-home"));

                mockMvc.perform(get("/me/profile")
                                .with(user("admin@talentlink.demo").roles("ADMIN")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("23. Form lỗi Validate (POST /register): Để trống họ tên, email sai định dạng, mật khẩu ngắn và không khớp")
        void registerFormValidation_InvalidInput_ReturnsRegisterViewWithFieldErrors() throws Exception {
                doAnswer(invocation -> {
                        BindingResult br = invocation.getArgument(1);
                        br.rejectValue("confirmPassword", "register.confirmPassword.mismatch",
                                        "Mật khẩu nhập lại không khớp với mật khẩu đã nhập");
                        return null;
                }).when(registrationValidator).validate(any(StudentRegisterDto.class), any(BindingResult.class));

                mockMvc.perform(post("/register")
                                .with(csrf())
                                .param("fullName", "")
                                .param("email", "not-an-email")
                                .param("password", "123")
                                .param("confirmPassword", "456"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("auth/register"))
                                .andExpect(model().attributeHasFieldErrors(
                                                "registerDto", "fullName", "email", "password", "confirmPassword"));

                verify(registrationService, never()).registerStudent(any());
        }

        @Test
        @DisplayName("24. Form lỗi Validate (POST /me/educations): Ngày bắt đầu sau ngày kết thúc và GPA > 4.0 bị báo lỗi trên form")
        void educationFormValidation_StartDateAfterEndDateAndInvalidGpa_ReturnsProfileViewWithFieldErrors()
                        throws Exception {
                mockMvc.perform(post("/me/educations")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf())
                                .param("schoolName", "Đại học Quốc Gia")
                                .param("major", "Khoa học Máy tính")
                                .param("startDate", "2026-09-01")
                                .param("endDate", "2022-06-01")
                                .param("gpa", "4.50"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("me/profile"))
                                .andExpect(model().attributeHasFieldErrors("educationDto", "endDate", "gpa"));

                verify(educationService, never()).createEducation(anyString(), any(EducationDto.class));
        }

        @Test
        @DisplayName("25. Bảo mật CSRF (Trường hợp lỗi 403): Gửi form POST không kèm CSRF token bị chặn 403 Forbidden")
        void csrfProtection_PostRegisterWithoutCsrfToken_Returns403Forbidden() throws Exception {
                mockMvc.perform(post("/register")
                                .param("fullName", "Sinh Viên Test")
                                .param("email", "test@talentlink.demo")
                                .param("password", "123456aA@")
                                .param("confirmPassword", "123456aA@"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("26. Trang lỗi thân thiện (/error/403, /error/404, /error/500): Trả đúng mã trạng thái HTTP và view lỗi (T4E7AAB)")
        void errorPages_FriendlyErrorEndpoints_ReturnExpectedStatusAndViews() throws Exception {
                mockMvc.perform(get("/error/403"))
                                .andExpect(status().isForbidden())
                                .andExpect(view().name("error/403"));

                mockMvc.perform(get("/error/404"))
                                .andExpect(status().isNotFound())
                                .andExpect(view().name("error/404"));

                mockMvc.perform(get("/error/500"))
                                .andExpect(status().isInternalServerError())
                                .andExpect(view().name("error/500"));
        }

        @Test
        @DisplayName("27. Form lỗi Validate (POST /change-password): Không cho phép đặt mật khẩu mới trùng mật khẩu cũ (T4E7AAB)")
        void changePasswordFormValidation_NewPasswordSameAsCurrent_ReturnsChangePasswordViewWithFieldError()
                        throws Exception {
                mockMvc.perform(post("/change-password")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf())
                                .param("currentPassword", "123456aA@")
                                .param("newPassword", "123456aA@")
                                .param("confirmNewPassword", "123456aA@"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("auth/change-password"))
                                .andExpect(model().attributeHasFieldErrors("changePasswordDto", "newPassword"));

                verify(passwordService, never()).changePassword(anyString(), any());
        }

        @Test
        @DisplayName("28. Trang xem trước hồ sơ (/me/profile/preview): Đủ thông tin như Đối tác thấy và ẩn Email & SĐT (T4E7AAC)")
        void profilePreview_AsStudent_RendersAllSectionsAndHidesEmailAndPhone() throws Exception {
                Education edu = new Education();
                edu.setId(1L);
                edu.setSchoolName("Đại học Bách Khoa Hà Nội");
                edu.setMajor("Kỹ thuật Phần mềm");
                edu.setStartDate(LocalDate.of(2022, 9, 1));

                StudentSkillViewDto javaSkill = new StudentSkillViewDto(
                                1L, 1L, "Java", "Ngôn ngữ", 5, "Mức 5 — Chuyên gia", "Làm chủ Java 17");

                Project proj = new Project();
                proj.setId(1L);
                proj.setProjectName("Hệ thống TalentLink");
                proj.setRoleInProject("Backend Developer");
                proj.setGithubUrl("https://github.com/VTADuong/talentlink-project");

                Certificate cert = new Certificate();
                cert.setId(1L);
                cert.setCertificateName("IELTS 7.5");
                cert.setIssuingOrganization("British Council");

                ProfilePreviewDto previewDto = new ProfilePreviewDto(
                                1L,
                                "Sinh Viên Demo 01",
                                null,
                                "S",
                                LocalDate.of(2004, 5, 15),
                                "Java Backend Fresher",
                                "Hà Nội",
                                "Sinh viên năm cuối định hướng Java Spring Boot.",
                                0,
                                "PRIVATE",
                                false,
                                "DRAFT",
                                List.of(edu),
                                Map.of("Ngôn ngữ", List.of(javaSkill)),
                                List.of(proj),
                                List.of(cert));

                when(profilePreviewService.getMyProfilePreview("student01@talentlink.demo")).thenReturn(previewDto);

                mockMvc.perform(get("/me/profile/preview")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("me/profile-preview"))
                                .andExpect(content().string(containsString("Sinh Viên Demo 01")))
                                .andExpect(content().string(containsString("Đại học Bách Khoa Hà Nội")))
                                .andExpect(content().string(containsString("Hệ thống TalentLink")))
                                .andExpect(content().string(containsString("IELTS 7.5")))
                                .andExpect(content().string(containsString("Email: Đã ẩn khỏi góc nhìn Đối tác")))
                                .andExpect(content().string(not(containsString("student01@talentlink.demo"))))
                                .andExpect(content().string(not(containsString("0901234501"))));
        }

        @Test
        @DisplayName("29. Mức hoàn thiện hồ sơ (/me/profile): Hiển thị thanh tiến độ % và danh sách phần còn thiếu có link nhảy đúng mục (T4E7AAD)")
        void myProfile_RendersCompletenessProgressBarAndMissingSectionAnchors() throws Exception {
                mockMvc.perform(get("/me/profile")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("me/profile"))
                                .andExpect(content().string(containsString("Mức hoàn thiện hồ sơ")))
                                .andExpect(content().string(containsString("40%")))
                                .andExpect(content().string(containsString("#section-projects")))
                                .andExpect(content().string(containsString("+20%")));
        }

        @Test
        @DisplayName("30. Gửi duyệt & Rút về Riêng tư (/me/profile/submit-approval & withdraw-private): Chuyển hướng /me/profile thành công (T4E7AAE)")
        void profileWorkflowEndpoints_SubmitAndWithdraw_RedirectToProfile() throws Exception {
                mockMvc.perform(post("/me/profile/submit-approval")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/profile"));

                verify(profileWorkflowService).submitForApproval("student01@talentlink.demo");

                mockMvc.perform(post("/me/profile/withdraw-private")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/profile"));

                verify(profileWorkflowService).withdrawToPrivate("student01@talentlink.demo");
        }

        @Test
        @DisplayName("31. Quản trị duyệt hồ sơ (/admin/reviews): Chỉ ADMIN được vào hàng chờ duyệt, STUDENT bị chặn 403 (T4E7AAF)")
        void adminReviews_RoleAccessAndQueueRendering() throws Exception {
                when(adminReviewService.getPendingQueue(0, 8))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.emptyList()));
                when(adminReviewService.getUserMapForProfiles(any())).thenReturn(Collections.emptyMap());
                when(adminReviewService.listRecentReviewLogs()).thenReturn(Collections.emptyList());
                when(adminReviewService.countPendingProfiles()).thenReturn(0L);

                mockMvc.perform(get("/admin/reviews")
                                .with(user("admin@talentlink.demo").roles("ADMIN")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("admin/reviews"))
                                .andExpect(content().string(containsString("Hàng chờ duyệt hồ sơ")));

                mockMvc.perform(get("/admin/reviews")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("32. Thông tin công ty Đối tác (/partner/company): Chỉ PARTNER truy cập được, validate form lỗi và STUDENT bị chặn 403 (T4E7AB0)")
        void partnerCompany_RoleAccessAndValidation() throws Exception {
                User partner = new User();
                partner.setId(2L);
                partner.setEmail("partner1@talentlink.demo");
                partner.setFullName("Đối Tác Demo");

                Company company = new Company();
                company.setId(1L);
                company.setUserId(2L);
                company.setCompanyName("TalentTech Demo");
                company.setIndustry("Phát triển phần mềm & Công nghệ thông tin");
                company.setCompanySize("50 – 200 nhân sự");
                company.setAddress("Hà Nội");
                company.setDescription("Công ty công nghệ đối tác trên nền tảng TalentLink.");

                when(partnerCompanyService.getCurrentPartner("partner1@talentlink.demo")).thenReturn(partner);
                when(partnerCompanyService.getOrCreateMyCompany("partner1@talentlink.demo")).thenReturn(company);
                when(partnerCompanyService.buildFormDto("partner1@talentlink.demo"))
                                .thenReturn(new PartnerCompanyDto());

                // PARTNER truy cập /partner/company -> 200 OK
                mockMvc.perform(get("/partner/company")
                                .with(user("partner1@talentlink.demo").roles("PARTNER")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/company"))
                                .andExpect(content().string(containsString("TalentTech Demo")));

                // STUDENT truy cập /partner/company -> 403 Forbidden
                mockMvc.perform(get("/partner/company")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));

                // PARTNER gửi form thiếu tên & sai website -> trả về form kèm lỗi field
                mockMvc.perform(post("/partner/company")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("companyName", "")
                                .param("industry", "")
                                .param("companySize", "")
                                .param("address", "")
                                .param("website", "invalid-url")
                                .param("description", "ngan"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/company"))
                                .andExpect(model().attributeHasFieldErrors(
                                                "companyDto", "companyName", "industry", "companySize", "address",
                                                "website", "description"));
        }

        @Test
        @DisplayName("33. Trang tìm ứng viên (/partner/candidates): Giữ bộ lọc nhiều kỹ năng/mức/từ khóa trên URL (GET) và chỉ cho PARTNER truy cập (T4E7AB1)")
        void partnerCandidatesSearch_GetQueryParamsPreservedAndRoleProtected() throws Exception {
                when(partnerCandidateSearchService.searchPublicCandidates(any()))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.emptyList()));
                when(partnerCandidateSearchService.listFilterableSkills()).thenReturn(Collections.emptyList());

                mockMvc.perform(get("/partner/candidates")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .param("keyword", "Java")
                                .param("location", "Hà Nội")
                                .param("skillIds", "1", "3")
                                .param("minLevel", "3")
                                .param("sortBy", "completeness")
                                .param("page", "0"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/candidates"))
                                .andExpect(content().string(containsString("Java")))
                                .andExpect(content().string(containsString("Hà Nội")));

                mockMvc.perform(get("/partner/candidates")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("34. Trang Shortlist của tôi (/partner/shortlist): Phân trang cho PARTNER và chặn STUDENT 403 (T4E7AB3)")
        void partnerShortlistPage_PaginatedForPartnerAndForbiddenForStudent() throws Exception {
                ShortlistCardDto card = new ShortlistCardDto(
                                1L, 10L, "Nguyễn Văn Tiềm Năng", null, "N",
                                "Java Backend Fresher", "Hà Nội", 90, true,
                                "Phỏng vấn vòng kỹ thuật",
                                LocalDateTime.of(2026, 12, 8, 18, 15),
                                LocalDateTime.of(2026, 12, 8, 18, 15),
                                Collections.emptyList());

                when(partnerShortlistService.getMyShortlistPage("partner1@talentlink.demo", 0, 6))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(card)));

                mockMvc.perform(get("/partner/shortlist")
                                .with(user("partner1@talentlink.demo").roles("PARTNER")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/shortlist"))
                                .andExpect(content().string(containsString("Nguyễn Văn Tiềm Năng")))
                                .andExpect(content().string(containsString("Phỏng vấn vòng kỹ thuật")));

                mockMvc.perform(get("/partner/shortlist")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("35. Thêm/bỏ Shortlist kèm ghi chú riêng & chặn thêm trùng, giữ nguyên redirectUrl (T4E7AB3)")
        void partnerShortlistActions_AddDuplicateRemove_RedirectsCleanly() throws Exception {
                ShortlistItem saved = new ShortlistItem();
                saved.setId(1L);
                saved.setProfileId(10L);
                saved.setPrivateNote("Ưu tiên Java");

                when(partnerShortlistService.addToShortlist("partner1@talentlink.demo", 10L, "Ưu tiên Java"))
                                .thenReturn(saved);
                when(partnerShortlistService.addToShortlist("partner1@talentlink.demo", 11L, "Trùng"))
                                .thenThrow(new BusinessException(
                                                "Ứng viên này đã có trong danh sách Shortlist của bạn! Không thể thêm trùng."));

                // 1. Thêm hợp lệ từ trang tìm kiếm -> redirect về đúng trang kèm query params
                mockMvc.perform(post("/partner/shortlist/add")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("profileId", "10")
                                .param("privateNote", "Ưu tiên Java")
                                .param("redirectUrl", "/partner/candidates?keyword=Java"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/partner/candidates?keyword=Java"));

                // 2. Thêm trùng -> bắt BusinessException, flash cảnh báo và redirect sạch
                mockMvc.perform(post("/partner/shortlist/add")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("profileId", "11")
                                .param("privateNote", "Trùng")
                                .param("redirectUrl", "/partner/candidates/11"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/partner/candidates/11"));

                // 3. Bỏ ứng viên khỏi Shortlist
                mockMvc.perform(post("/partner/shortlist/10/remove")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("redirectUrl", "/partner/shortlist?page=0&size=6"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/partner/shortlist?page=0&size=6"));

                verify(partnerShortlistService).removeFromShortlist("partner1@talentlink.demo", 10L);
        }

        @Test
        @DisplayName("36. Danh sách yêu cầu phỏng vấn của Đối tác (/partner/interviews): Hiển thị trạng thái cho PARTNER và chặn STUDENT 403 (T4E7AB4)")
        void partnerInterviewsList_DisplaysStatusForPartnerAndForbiddenForStudent() throws Exception {
                PartnerInterviewViewDto view = new PartnerInterviewViewDto(
                                1L, 10L, "Lê Hoàng Nam", null, "N", "Java Fresher", true,
                                "Java Backend Fresher", "ONLINE", "Trực tuyến (Online)",
                                LocalDateTime.of(2026, 12, 20, 10, 0),
                                "Phỏng vấn qua Google Meet",
                                "PENDING", "Chờ phản hồi", "bg-warning text-dark",
                                null,
                                LocalDateTime.of(2026, 12, 8, 18, 30),
                                LocalDateTime.of(2026, 12, 8, 18, 30));

                when(partnerInterviewService.listMyInterviewRequests("partner1@talentlink.demo", "ALL", 0, 8))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(view)));
                when(partnerInterviewService.countMyRequests("partner1@talentlink.demo")).thenReturn(1L);

                mockMvc.perform(get("/partner/interviews")
                                .with(user("partner1@talentlink.demo").roles("PARTNER")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/interviews"))
                                .andExpect(content().string(containsString("Lê Hoàng Nam")))
                                .andExpect(content().string(containsString("Java Backend Fresher")))
                                .andExpect(content().string(containsString("Chờ phản hồi")));

                mockMvc.perform(get("/partner/interviews")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("37. Form gửi yêu cầu phỏng vấn (POST /partner/candidates/{id}/interview-request): Validate thời gian sau hiện tại & chặn trùng đang xử lý (T4E7AB4)")
        void partnerInterviewRequestForm_ValidatesFutureTimeAndBlocksDuplicate() throws Exception {
                ProfilePreviewDto preview = new ProfilePreviewDto(
                                10L, "Lê Hoàng Nam", null, "N", LocalDate.of(2004, 1, 1),
                                "Java Fresher", "Hà Nội", "Bio", 1, "PUBLIC", true, "APPROVED",
                                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(),
                                Collections.emptyList());

                when(partnerCandidateSearchService.getPublicCandidateDetail(10L)).thenReturn(preview);
                when(partnerInterviewService.createInterviewRequest(anyString(), any(), any()))
                                .thenReturn(new InterviewRequest());

                // 1. Form lỗi: trống vị trí, hình thức sai, thời gian ở quá khứ -> trả lại form
                // kèm lỗi field
                mockMvc.perform(post("/partner/candidates/10/interview-request")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("positionTitle", "")
                                .param("interviewMode", "INVALID")
                                .param("proposedTime", "2020-01-01T09:00"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("partner/candidate-detail"))
                                .andExpect(model().attributeHasFieldErrors(
                                                "interviewRequestForm", "positionTitle", "interviewMode",
                                                "proposedTime"));

                // 2. Form hợp lệ -> gửi thành công và chuyển hướng tới /partner/interviews
                mockMvc.perform(post("/partner/candidates/10/interview-request")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("positionTitle", "Java Backend Fresher")
                                .param("interviewMode", "ONLINE")
                                .param("proposedTime", "2028-06-15T09:30")
                                .param("note", "Phỏng vấn kỹ thuật vòng 1"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/partner/interviews"));

                // 3. Đã có yêu cầu đang xử lý -> chặn gửi trùng và chuyển hướng lại trang chi
                // tiết
                when(partnerInterviewService.createInterviewRequest(anyString(), any(), any()))
                                .thenThrow(new BusinessException(
                                                "Bạn đã có yêu cầu phỏng vấn đang xử lý cho ứng viên này."));

                mockMvc.perform(post("/partner/candidates/10/interview-request")
                                .with(user("partner1@talentlink.demo").roles("PARTNER"))
                                .with(csrf())
                                .param("positionTitle", "Java Backend Fresher")
                                .param("interviewMode", "OFFLINE")
                                .param("proposedTime", "2028-06-20T14:00"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/partner/candidates/10"));
        }

        @Test
        @DisplayName("38. Admin xử lý yêu cầu phỏng vấn (/admin/interviews): Chuyển cho sinh viên, hủy yêu cầu và chặn vai trò khác 403 (T4E7AB5)")
        void adminInterviewsWorkflow_ForwardCancelAndRoleProtected() throws Exception {
                InterviewWorkflowViewDto dto = new InterviewWorkflowViewDto(
                                5L, 10L, "Rikkei Software", "HR Rikkei", "Lê Hoàng Nam",
                                null, "N", "Java Fresher", "Java Backend Fresher",
                                "ONLINE", "Trực tuyến (Online)",
                                LocalDateTime.of(2026, 12, 22, 9, 30), null,
                                "Phỏng vấn kỹ thuật", null, null,
                                "PENDING", "Đã gửi (Chờ chuyển)", "bg-warning text-dark",
                                null, null, null, null,
                                LocalDateTime.of(2026, 12, 8, 18, 40));

                when(interviewWorkflowService.listAllForAdmin("ALL", 0, 8))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(dto)));

                mockMvc.perform(get("/admin/interviews")
                                .with(user("admin@talentlink.demo").roles("ADMIN")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("admin/interviews"))
                                .andExpect(content().string(containsString("Rikkei Software")))
                                .andExpect(content().string(containsString("Chuyển cho sinh viên")));

                mockMvc.perform(post("/admin/interviews/5/forward")
                                .with(user("admin@talentlink.demo").roles("ADMIN"))
                                .with(csrf())
                                .param("adminNote", "Chuyển ứng viên xác nhận"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/admin/interviews"));
                verify(interviewWorkflowService).forwardToStudent("admin@talentlink.demo", 5L,
                                "Chuyển ứng viên xác nhận");

                mockMvc.perform(post("/admin/interviews/5/cancel")
                                .with(user("admin@talentlink.demo").roles("ADMIN"))
                                .with(csrf())
                                .param("cancelReason", "Đóng vị trí"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/admin/interviews"));
                verify(interviewWorkflowService).cancelByAdmin("admin@talentlink.demo", 5L, "Đóng vị trí");

                // Cô lập phân quyền: PARTNER & STUDENT bị chặn 403
                mockMvc.perform(get("/admin/interviews")
                                .with(user("partner1@talentlink.demo").roles("PARTNER")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("39. Sinh viên xem & phản hồi yêu cầu phỏng vấn (/me/interviews): Chấp nhận chốt lịch hẹn, từ chối có lý do, chặn PARTNER 403 (T4E7AB5)")
        void studentInterviewsWorkflow_AcceptConfirmScheduleDeclineWithReasonAndRoleProtected() throws Exception {
                LocalDateTime schedule = LocalDateTime.of(2026, 12, 22, 9, 30);
                InterviewWorkflowViewDto dto = new InterviewWorkflowViewDto(
                                5L, 10L, "Rikkei Software", "HR Rikkei", "Sinh Viên 01",
                                null, "S", "Java Fresher", "Java Backend Fresher",
                                "ONLINE", "Trực tuyến (Online)",
                                schedule, null,
                                "Phỏng vấn kỹ thuật", "Admin đã chuyển", null,
                                "FORWARDED", "Đã chuyển cho sinh viên", "bg-primary",
                                "Admin", LocalDateTime.of(2026, 12, 8, 18, 45), null, null,
                                LocalDateTime.of(2026, 12, 8, 18, 40));

                InterviewRequest accepted = new InterviewRequest();
                accepted.setId(5L);
                accepted.setScheduledAt(schedule);

                when(interviewWorkflowService.listForStudent("student01@talentlink.demo", "ALL", 0, 8))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(dto)));
                when(interviewWorkflowService.acceptByStudent("student01@talentlink.demo", 5L, "Em đồng ý"))
                                .thenReturn(accepted);

                mockMvc.perform(get("/me/interviews")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("me/interviews"))
                                .andExpect(content().string(containsString("Rikkei Software")))
                                .andExpect(content().string(containsString("Chấp nhận")));

                mockMvc.perform(post("/me/interviews/5/accept")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf())
                                .param("responseNote", "Em đồng ý"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/interviews"));
                verify(interviewWorkflowService).acceptByStudent("student01@talentlink.demo", 5L, "Em đồng ý");

                mockMvc.perform(post("/me/interviews/5/decline")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf())
                                .param("declineReason", "Em bận lịch thi cuối kỳ"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/interviews"));
                verify(interviewWorkflowService).declineByStudent("student01@talentlink.demo", 5L,
                                "Em bận lịch thi cuối kỳ");

                // Cô lập phân quyền: PARTNER không vào được /me/interviews
                mockMvc.perform(get("/me/interviews")
                                .with(user("partner1@talentlink.demo").roles("PARTNER")))
                                .andExpect(status().isForbidden())
                                .andExpect(forwardedUrl("/error/403"));
        }

        @Test
        @DisplayName("40. Chuông thông báo Header & Trang danh sách thông báo (/notifications): Hiển thị số chưa đọc và chặn khách chưa đăng nhập (T4E7AB6)")
        void notificationsList_DisplaysUnreadCountOnBellAndRequiresLogin() throws Exception {
                Notification n = new Notification();
                n.setId(15L);
                n.setUserId(1L);
                n.setType("PROFILE_APPROVED");
                n.setTitle("Hồ sơ của bạn đã được duyệt Công khai");
                n.setMessage("Quản trị viên đã phê duyệt hồ sơ của bạn.");
                n.setTargetUrl("/me/profile");
                n.setRead(false);
                n.setCreatedAt(LocalDateTime.of(2026, 12, 8, 18, 55));

                when(notificationService.countUnreadByEmail("student01@talentlink.demo")).thenReturn(3L);
                when(notificationService.countAllByEmail("student01@talentlink.demo")).thenReturn(3L);
                when(notificationService.listNotifications("student01@talentlink.demo", false, 0, 10))
                                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(n)));

                // Trang danh sách thông báo hiển thị số chưa đọc trên chuông Header và nội dung
                // thông báo
                mockMvc.perform(get("/notifications")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("notifications/list"))
                                .andExpect(model().attribute("unreadNotificationCount", 3L))
                                .andExpect(content().string(containsString("Hồ sơ của bạn đã được duyệt Công khai")))
                                .andExpect(content().string(containsString("bi-bell-fill")))
                                .andExpect(content().string(containsString("Đọc tất cả")));

                // Chưa đăng nhập truy cập /notifications -> chuyển hướng /login
                mockMvc.perform(get("/notifications"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("41. Mở thông báo (/notifications/{id}/open) đánh dấu đã đọc + chuyển đúng trang & Nút Đọc tất cả (T4E7AB6)")
        void notificationsActions_OpenMarksReadAndRedirects_MarkAllReadWorks() throws Exception {
                when(notificationService.openAndMarkAsRead("student01@talentlink.demo", 15L))
                                .thenReturn("/me/profile");
                when(notificationService.markAllAsRead("student01@talentlink.demo")).thenReturn(3);

                mockMvc.perform(get("/notifications/15/open")
                                .with(user("student01@talentlink.demo").roles("STUDENT")))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/me/profile"));
                verify(notificationService).openAndMarkAsRead("student01@talentlink.demo", 15L);

                mockMvc.perform(post("/notifications/read-all")
                                .with(user("student01@talentlink.demo").roles("STUDENT"))
                                .with(csrf()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/notifications"));
                verify(notificationService).markAllAsRead("student01@talentlink.demo");
        }

    @Test
    @DisplayName("42. Dashboard thống kê Quản trị (/admin): Hiển thị đủ 4 biểu đồ Chart.js từ truy vấn gộp và chặn vai trò khác 403 (T4E7AB7)")
    void adminDashboardStats_RendersChartJsAndProtectedByRole() throws Exception {
        AdminDashboardStatsDto stats = new AdminDashboardStatsDto(
                20L, 12L, 3L, 10L, 5L, 8L,
                List.of("Riêng tư", "Chờ duyệt", "Công khai", "Bị từ chối"),
                List.of(4L, 3L, 12L, 1L),
                List.of("Java", "Spring Boot"),
                List.of(15L, 11L),
                List.of("Đã gửi", "Đã chuyển SV", "Đã chốt lịch", "Đã từ chối", "Đã hủy"),
                List.of(2L, 2L, 5L, 1L, 0L),
                List.of("07/12", "08/12"),
                List.of(3L, 5L));

        when(adminDashboardService.getDashboardStats()).thenReturn(stats);

        mockMvc.perform(get("/admin")
                        .with(user("admin@talentlink.demo").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard/admin-home"))
                .andExpect(model().attributeExists("dashboardStats"))
                .andExpect(content().string(containsString("chart.umd.min.js")))
                .andExpect(content().string(containsString("profileStatusChart")))
                .andExpect(content().string(containsString("topSkillsChart")))
                .andExpect(content().string(containsString("interviewStatusChart")))
                .andExpect(content().string(containsString("registrationsChart")));

        mockMvc.perform(get("/admin")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }
}
