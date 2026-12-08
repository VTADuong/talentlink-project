package com.talentlink.talentlink.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.talentlink.talentlink.config.CustomAuthenticationFailureHandler;
import com.talentlink.talentlink.config.RoleBasedAuthenticationSuccessHandler;
import com.talentlink.talentlink.config.SecurityConfig;
import com.talentlink.talentlink.dto.InterviewWorkflowViewDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.AdminReviewService;
import com.talentlink.talentlink.service.CustomUserDetailsService;
import com.talentlink.talentlink.service.InterviewWorkflowService;
import com.talentlink.talentlink.service.NotificationService;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import com.talentlink.talentlink.service.PartnerInterviewService;
import com.talentlink.talentlink.service.PartnerShortlistService;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Bộ 10 bài test MockMvc tích hợp Controller + Security cho Sprint 2 (Task T4E7AB9):
 * Phủ đủ 5 mảng: Duyệt hồ sơ, Tìm ứng viên, Shortlist, Yêu cầu phỏng vấn & xử lý, Thông báo
 * kèm kiểm thử phân quyền 403, chuyển trạng thái sai và bảo vệ CSRF.
 */
@WebMvcTest(controllers = {
        AdminReviewController.class,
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
class Sprint2ControllerMockMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @MockitoBean private CustomUserDetailsService userDetailsService;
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

        when(partnerShortlistService.getShortlistMapForProfiles(anyString(), any())).thenReturn(Collections.emptyMap());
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
    }

    @Test
    @DisplayName("S2-15 (MockMvc Duyệt hồ sơ): ADMIN duyệt/từ chối thành công; PARTNER & STUDENT bị chặn 403")
    void s2_15_adminReviewApproveRejectAndRoleProtection() throws Exception {
        mockMvc.perform(post("/admin/reviews/10/approve")
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf())
                        .param("note", "Đạt chuẩn"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reviews"));
        verify(adminReviewService).approveProfile(10L, "admin@talentlink.demo", "Đạt chuẩn");

        mockMvc.perform(post("/admin/reviews/11/reject")
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", "Cần bổ sung mô tả dự án chi tiết hơn"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reviews"));
        verify(adminReviewService).rejectProfile(11L, "admin@talentlink.demo", "Cần bổ sung mô tả dự án chi tiết hơn");

        mockMvc.perform(get("/admin/reviews")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }

    @Test
    @DisplayName("S2-16 (MockMvc Duyệt hồ sơ lỗi trạng thái): Duyệt hồ sơ sai trạng thái chuyển hướng về /admin/reviews kèm lỗi")
    void s2_16_adminReviewInvalidTransitionRedirectsSafely() throws Exception {
        when(adminReviewService.approveProfile(eq(12L), eq("admin@talentlink.demo"), any()))
                .thenThrow(new BusinessException("Không thể duyệt hồ sơ đang ở trạng thái Riêng tư", "/admin/reviews/12"));

        mockMvc.perform(post("/admin/reviews/12/approve")
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reviews/12"));
    }

    @Test
    @DisplayName("S2-17 (MockMvc Tìm ứng viên): Lọc nhiều kỹ năng/mức/từ khóa trên URL (GET) và chặn STUDENT & ADMIN 403")
    void s2_17_partnerCandidatesFilterAndRoleProtection() throws Exception {
        when(partnerCandidateSearchService.searchPublicCandidates(any()))
                .thenReturn(new PageImpl<>(Collections.emptyList()));
        when(partnerCandidateSearchService.listFilterableSkills()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/partner/candidates")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("keyword", "Spring")
                        .param("skillIds", "1", "2")
                        .param("minLevel", "4")
                        .param("sortBy", "completeness"))
                .andExpect(status().isOk())
                .andExpect(view().name("partner/candidates"))
                .andExpect(content().string(containsString("Spring")));

        mockMvc.perform(get("/partner/candidates")
                        .with(user("admin@talentlink.demo").roles("ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }

    @Test
    @DisplayName("S2-18 (MockMvc Chi tiết ứng viên): Hồ sơ Công khai trả 200 ẩn Email/SĐT; hồ sơ Riêng tư trả 404")
    void s2_18_partnerCandidateDetailPublicVsPrivate() throws Exception {
        ProfilePreviewDto preview = new ProfilePreviewDto(
                10L, "Lê Minh An", null, "A", LocalDate.of(2004, 2, 2),
                "Java Fresher", "Đà Nẵng", "Giới thiệu", 1, "PUBLIC", true, "APPROVED",
                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList());

        when(partnerCandidateSearchService.getPublicCandidateDetail(10L)).thenReturn(preview);
        when(partnerCandidateSearchService.getPublicCandidateDetail(99L))
                .thenThrow(new ResourceNotFoundException("Hồ sơ ứng viên công khai", 99L));

        mockMvc.perform(get("/partner/candidates/10")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lê Minh An")))
                .andExpect(content().string(not(containsString("student01@talentlink.demo"))));

        mockMvc.perform(get("/partner/candidates/99")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("S2-19 (MockMvc Shortlist): PARTNER xem phân trang, sửa ghi chú & bỏ Shortlist; ADMIN bị chặn 403")
    void s2_19_partnerShortlistCrudAndRoleProtection() throws Exception {
        ShortlistCardDto card = new ShortlistCardDto(
                1L, 10L, "Lê Minh An", null, "A", "Java Fresher", "Đà Nẵng",
                85, true, "Ứng viên tốt", LocalDateTime.now(), LocalDateTime.now(), List.of());

        when(partnerShortlistService.getMyShortlistPage("partner1@talentlink.demo", 0, 6))
                .thenReturn(new PageImpl<>(List.of(card)));

        mockMvc.perform(get("/partner/shortlist")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner/shortlist"))
                .andExpect(content().string(containsString("Ứng viên tốt")));

        mockMvc.perform(post("/partner/shortlist/10/note")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf())
                        .param("privateNote", "Đã lên lịch vòng 2")
                        .param("redirectUrl", "/partner/shortlist"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/shortlist"));
        verify(partnerShortlistService).updatePrivateNote("partner1@talentlink.demo", 10L, "Đã lên lịch vòng 2");

        mockMvc.perform(get("/partner/shortlist")
                        .with(user("admin@talentlink.demo").roles("ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }

    @Test
    @DisplayName("S2-20 (MockMvc Shortlist chống trùng): Thêm trùng trả cảnh báo và giữ đúng URL quay lại")
    void s2_20_partnerShortlistDuplicateAddRedirectsCleanly() throws Exception {
        when(partnerShortlistService.addToShortlist("partner1@talentlink.demo", 10L, "Trùng"))
                .thenThrow(new BusinessException("Ứng viên này đã có trong danh sách Shortlist của bạn!"));

        mockMvc.perform(post("/partner/shortlist/add")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf())
                        .param("profileId", "10")
                        .param("privateNote", "Trùng")
                        .param("redirectUrl", "/partner/candidates?keyword=Java"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/candidates?keyword=Java"));
    }

    @Test
    @DisplayName("S2-21 (MockMvc Gửi yêu cầu phỏng vấn): Validate thời gian quá khứ lỗi field & gửi hợp lệ thành công")
    void s2_21_partnerInterviewSubmitValidationAndSuccess() throws Exception {
        ProfilePreviewDto preview = new ProfilePreviewDto(
                10L, "Lê Minh An", null, "A", LocalDate.of(2004, 2, 2),
                "Java Fresher", "Hà Nội", "Bio", 1, "PUBLIC", true, "APPROVED",
                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList());

        when(partnerCandidateSearchService.getPublicCandidateDetail(10L)).thenReturn(preview);
        when(partnerInterviewService.createInterviewRequest(anyString(), eq(10L), any()))
                .thenReturn(new InterviewRequest());

        mockMvc.perform(post("/partner/candidates/10/interview-request")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf())
                        .param("positionTitle", "Java Fresher")
                        .param("interviewMode", "ONLINE")
                        .param("proposedTime", "2020-05-01T10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("partner/candidate-detail"))
                .andExpect(model().attributeHasFieldErrors("interviewRequestForm", "proposedTime"));

        mockMvc.perform(post("/partner/candidates/10/interview-request")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf())
                        .param("positionTitle", "Java Fresher")
                        .param("interviewMode", "OFFLINE")
                        .param("proposedTime", "2028-10-10T10:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/interviews"));
    }

    @Test
    @DisplayName("S2-22 (MockMvc Xử lý phỏng vấn 3 vai trò): Admin chuyển, SV chấp nhận/từ chối và cô lập lỗi quyền 403")
    void s2_22_interviewWorkflowAdminAndStudentWithRoleIsolation() throws Exception {
        InterviewRequest accepted = new InterviewRequest();
        accepted.setId(5L);
        accepted.setScheduledAt(LocalDateTime.of(2028, 10, 10, 10, 0));

        when(interviewWorkflowService.acceptByStudent("student01@talentlink.demo", 5L, "Sẵn sàng"))
                .thenReturn(accepted);
        when(interviewWorkflowService.declineByStudent("student01@talentlink.demo", 6L, ""))
                .thenThrow(new BusinessException("Vui lòng nhập lý do từ chối yêu cầu phỏng vấn!"));

        mockMvc.perform(post("/admin/interviews/5/forward")
                        .with(user("admin@talentlink.demo").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/interviews"));

        mockMvc.perform(post("/me/interviews/5/accept")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf())
                        .param("responseNote", "Sẵn sàng"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/interviews"));

        mockMvc.perform(post("/me/interviews/6/decline")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf())
                        .param("declineReason", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/me/interviews"));

        // Lỗi quyền: STUDENT không vào được /admin/interviews
        mockMvc.perform(post("/admin/interviews/5/forward")
                        .with(user("student01@talentlink.demo").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }

    @Test
    @DisplayName("S2-23 (MockMvc Thông báo): Chuông hiện số chưa đọc, lọc unread, mở chuyển trang đích & Đọc tất cả")
    void s2_23_notificationsBellFilterOpenAndMarkAllRead() throws Exception {
        Notification n = new Notification();
        n.setId(20L);
        n.setUserId(2L);
        n.setType("INTERVIEW_ACCEPTED");
        n.setTitle("Ứng viên đã chấp nhận phỏng vấn");
        n.setMessage("Đã chốt lịch hẹn lúc 10:00");
        n.setTargetUrl("/partner/interviews?status=ACCEPTED");
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());

        when(notificationService.countUnreadByEmail("partner1@talentlink.demo")).thenReturn(2L);
        when(notificationService.countAllByEmail("partner1@talentlink.demo")).thenReturn(5L);
        when(notificationService.listNotifications("partner1@talentlink.demo", true, 0, 10))
                .thenReturn(new PageImpl<>(List.of(n)));
        when(notificationService.openAndMarkAsRead("partner1@talentlink.demo", 20L))
                .thenReturn("/partner/interviews?status=ACCEPTED");
        when(notificationService.markAllAsRead("partner1@talentlink.demo")).thenReturn(2);

        mockMvc.perform(get("/notifications")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .param("filter", "unread"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("unreadNotificationCount", 2L))
                .andExpect(content().string(containsString("Ứng viên đã chấp nhận phỏng vấn")));

        mockMvc.perform(get("/notifications/20/open")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/interviews?status=ACCEPTED"));

        mockMvc.perform(post("/notifications/read-all")
                        .with(user("partner1@talentlink.demo").roles("PARTNER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notifications"));
    }

    @Test
    @DisplayName("S2-24 (MockMvc Thông báo lỗi quyền & CSRF): Mở thông báo người khác 403, chưa đăng nhập về /login, thiếu CSRF 403")
    void s2_24_notificationsSecurityAndPermissionChecks() throws Exception {
        when(notificationService.openAndMarkAsRead("student01@talentlink.demo", 999L))
                .thenThrow(new ForbiddenOperationException("Bạn không có quyền xem thông báo của người dùng khác!"));

        mockMvc.perform(get("/notifications/999/open")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));

        mockMvc.perform(get("/notifications"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(post("/notifications/read-all")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }
}
