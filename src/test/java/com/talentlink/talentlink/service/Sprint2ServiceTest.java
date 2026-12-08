package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.InterviewRequestFormDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.NotificationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileReviewLogRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ShortlistRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Bộ 14 Unit Test tầng Service cho Sprint 2 (Task T4E7AB9 — Kiểm thử Sprint 2):
 * Phủ đủ 5 mảng: Duyệt hồ sơ, Tìm ứng viên, Shortlist, Yêu cầu phỏng vấn & xử lý, Thông báo
 * cùng các trường hợp lỗi quyền (403/404) và chuyển trạng thái sai (BusinessException).
 */
@ExtendWith(MockitoExtension.class)
class Sprint2ServiceTest {

    @Mock private ProfileRepository profileRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProfileReviewLogRepository reviewLogRepository;
    @Mock private ProfilePreviewService profilePreviewService;
    @Mock private ProfileSkillRepository profileSkillRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private AvatarService avatarService;
    @Mock private ShortlistRepository shortlistRepository;
    @Mock private InterviewRequestRepository interviewRequestRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationService mockNotificationService;

    private ProfileWorkflowService profileWorkflowService;
    private AdminReviewService adminReviewService;
    private PartnerCandidateSearchService candidateSearchService;
    private PartnerShortlistService shortlistService;
    private PartnerInterviewService partnerInterviewService;
    private InterviewWorkflowService interviewWorkflowService;
    private NotificationService realNotificationService;

    private User adminUser;
    private User partnerUser;
    private User studentUser;
    private Profile publicProfile;
    private Profile pendingProfile;

    @BeforeEach
    void setUp() {
        profileWorkflowService = new ProfileWorkflowService(null, null, null, null, null, null, null);
        adminReviewService = new AdminReviewService(
                profileRepository, userRepository, reviewLogRepository,
                profileWorkflowService, profilePreviewService, mockNotificationService);
        candidateSearchService = new PartnerCandidateSearchService(
                profileRepository, userRepository, profileSkillRepository,
                skillRepository, avatarService, profilePreviewService);
        shortlistService = new PartnerShortlistService(
                shortlistRepository, userRepository, profileRepository,
                profileSkillRepository, skillRepository, avatarService);
        partnerInterviewService = new PartnerInterviewService(
                interviewRequestRepository, userRepository, profileRepository,
                companyRepository, avatarService, mockNotificationService);
        interviewWorkflowService = new InterviewWorkflowService(
                interviewRequestRepository, userRepository, profileRepository,
                avatarService, mockNotificationService);
        realNotificationService = new NotificationService(notificationRepository, userRepository);

        adminUser = new User();
        adminUser.setId(1L);
        adminUser.setEmail("admin@talentlink.demo");
        adminUser.setFullName("Quản Trị Viên");
        adminUser.setRole("ADMIN");

        partnerUser = new User();
        partnerUser.setId(2L);
        partnerUser.setEmail("partner1@talentlink.demo");
        partnerUser.setFullName("Trần Tuyển Dụng");
        partnerUser.setRole("PARTNER");

        studentUser = new User();
        studentUser.setId(10L);
        studentUser.setEmail("student01@talentlink.demo");
        studentUser.setFullName("Nguyễn Minh Khôi");
        studentUser.setRole("STUDENT");

        publicProfile = new Profile();
        publicProfile.setId(100L);
        publicProfile.setUserId(10L);
        publicProfile.setApprovalStatus("APPROVED");
        publicProfile.setVisibility("PUBLIC");
        publicProfile.setOpenToWork(true);
        publicProfile.setHeadline("Java Backend Fresher");
        publicProfile.setLocation("Hà Nội");
        publicProfile.setCompletenessScore(90);

        pendingProfile = new Profile();
        pendingProfile.setId(101L);
        pendingProfile.setUserId(10L);
        pendingProfile.setApprovalStatus("PENDING");
        pendingProfile.setVisibility("PRIVATE");
        pendingProfile.setOpenToWork(false);
    }

    // ==================== 1. DUYỆT HỒ SƠ (3 TESTS) ====================

    @Test
    @DisplayName("S2-01 (Duyệt hồ sơ): Admin duyệt PENDING -> APPROVED, mở PUBLIC và tạo thông báo cho Sinh viên")
    void s2_01_adminApprovePendingProfile_UpdatesStatusAndNotifiesStudent() {
        when(profileRepository.findById(101L)).thenReturn(Optional.of(pendingProfile));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(adminUser));
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewLogRepository.save(any(ProfileReviewLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileReviewLog log = adminReviewService.approveProfile(101L, "admin@talentlink.demo", "Hồ sơ tốt");

        assertEquals("APPROVED", pendingProfile.getApprovalStatus());
        assertEquals("PUBLIC", pendingProfile.getVisibility());
        assertTrue(pendingProfile.isOpenToWork());
        assertEquals("APPROVED", log.getDecision());
        verify(mockNotificationService).createNotification(
                eq(10L), eq(NotificationType.PROFILE_APPROVED), anyString(), anyString(), eq("/me/profile"));
    }

    @Test
    @DisplayName("S2-02 (Duyệt hồ sơ): Admin từ chối PENDING -> REJECTED kèm lý do + thông báo; lý do ngắn bị chặn")
    void s2_02_adminRejectProfile_ValidReasonNotifiesAndShortReasonBlocked() {
        assertThrows(BusinessException.class,
                () -> adminReviewService.rejectProfile(101L, "admin@talentlink.demo", "ngắn"));

        when(profileRepository.findById(101L)).thenReturn(Optional.of(pendingProfile));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(adminUser));
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewLogRepository.save(any(ProfileReviewLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileReviewLog log = adminReviewService.rejectProfile(
                101L, "admin@talentlink.demo", "Thiếu link GitHub cho dự án cá nhân");

        assertEquals("REJECTED", pendingProfile.getApprovalStatus());
        assertEquals("PRIVATE", pendingProfile.getVisibility());
        assertEquals("Thiếu link GitHub cho dự án cá nhân", pendingProfile.getRejectionReason());
        assertEquals("REJECTED", log.getDecision());
        verify(mockNotificationService).createNotification(
                eq(10L), eq(NotificationType.PROFILE_REJECTED), anyString(), anyString(), eq("/me/profile"));
    }

    @Test
    @DisplayName("S2-03 (Chuyển trạng thái sai): Admin duyệt hồ sơ đang ở DRAFT hoặc đã APPROVED bị chặn BusinessException")
    void s2_03_adminApproveNonPendingProfile_ThrowsBusinessException() {
        Profile draftProfile = new Profile();
        draftProfile.setId(102L);
        draftProfile.setApprovalStatus("DRAFT");

        when(profileRepository.findById(102L)).thenReturn(Optional.of(draftProfile));
        when(profileRepository.findById(100L)).thenReturn(Optional.of(publicProfile));

        assertThrows(BusinessException.class,
                () -> adminReviewService.approveProfile(102L, "admin@talentlink.demo", "Duyệt nhầm"));
        assertThrows(BusinessException.class,
                () -> adminReviewService.rejectProfile(100L, "admin@talentlink.demo", "Từ chối hồ sơ đã công khai"));
        verify(reviewLogRepository, never()).save(any());
    }

    // ==================== 2. TÌM ỨNG VIÊN (3 TESTS) ====================

    @Test
    @DisplayName("S2-04 (Tìm ứng viên): Tìm kiếm qua JPA Specification và batch-load User/Skill không N+1")
    @SuppressWarnings("unchecked")
    void s2_04_searchPublicCandidates_UsesSpecificationAndBatchLoading() {
        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setKeyword("Java");
        filter.setLocation("Hà Nội");
        filter.setSkillIds(List.of(1L, 3L));
        filter.setMinLevel(3);

        when(profileRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(publicProfile), PageRequest.of(0, 9), 1));
        when(userRepository.findAllById(List.of(10L))).thenReturn(List.of(studentUser));
        when(profileSkillRepository.findByProfileIdIn(List.of(100L))).thenReturn(List.of());
        when(avatarService.extractInitialFromName("Nguyễn Minh Khôi")).thenReturn("K");

        Page<CandidateCardDto> result = candidateSearchService.searchPublicCandidates(filter);

        assertEquals(1, result.getTotalElements());
        assertEquals("Nguyễn Minh Khôi", result.getContent().get(0).getFullName());
        assertEquals(90, result.getContent().get(0).getCompletenessScore());
    }

    @Test
    @DisplayName("S2-05 (Tìm ứng viên): Kiểm tra chuyển đổi Sort giữa completenessScore DESC và updatedAt DESC")
    void s2_05_resolveSort_SupportsCompletenessAndDefaultUpdated() {
        var completenessSort = candidateSearchService.resolveSort("completeness");
        assertNotNull(completenessSort.getOrderFor("completenessScore"));
        assertTrue(completenessSort.getOrderFor("completenessScore").isDescending());

        var updatedSort = candidateSearchService.resolveSort("updated");
        assertNotNull(updatedSort.getOrderFor("updatedAt"));
        assertTrue(updatedSort.getOrderFor("updatedAt").isDescending());

        var defaultSort = candidateSearchService.resolveSort(null);
        assertNotNull(defaultSort.getOrderFor("updatedAt"));
        assertTrue(defaultSort.getOrderFor("updatedAt").isDescending());
    }

    @Test
    @DisplayName("S2-06 (Lỗi quyền xem hồ sơ): Đối tác xem chi tiết hồ sơ PENDING hoặc PRIVATE bị chặn 404")
    void s2_06_getPublicCandidateDetail_NonPublicThrowsNotFound() {
        ProfilePreviewDto pendingPreview = new ProfilePreviewDto(
                101L, "Ứng viên Chờ duyệt", null, "C", LocalDate.of(2004, 1, 1),
                "Dev", "Hà Nội", "Bio", 0, "PRIVATE", false, "PENDING",
                Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList());

        when(profilePreviewService.getProfilePreviewById(101L)).thenReturn(pendingPreview);

        assertThrows(ResourceNotFoundException.class,
                () -> candidateSearchService.getPublicCandidateDetail(101L));
    }

    // ==================== 3. SHORTLIST (3 TESTS) ====================

    @Test
    @DisplayName("S2-07 (Shortlist): Thêm ứng viên Công khai kèm ghi chú; ghi chú > 1000 ký tự bị chặn")
    void s2_07_addToShortlist_ValidSavesAndOversizeNoteBlocked() {
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partnerUser));
        when(profileRepository.findById(100L)).thenReturn(Optional.of(publicProfile));
        when(shortlistRepository.existsByPartnerUserIdAndProfileId(2L, 100L)).thenReturn(false);
        when(shortlistRepository.save(any(ShortlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

        ShortlistItem saved = shortlistService.addToShortlist("partner1@talentlink.demo", 100L, "Rất phù hợp team Java");
        assertEquals("Rất phù hợp team Java", saved.getPrivateNote());

        String tooLongNote = "A".repeat(1001);
        assertThrows(BusinessException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 100L, tooLongNote));
    }

    @Test
    @DisplayName("S2-08 (Shortlist lỗi trùng & không công khai): Chặn thêm trùng và chặn hồ sơ PENDING")
    void s2_08_addToShortlist_DuplicateAndNonPublicBlocked() {
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partnerUser));
        when(profileRepository.findById(100L)).thenReturn(Optional.of(publicProfile));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(pendingProfile));
        when(shortlistRepository.existsByPartnerUserIdAndProfileId(2L, 100L)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 100L, "Trùng"));
        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 101L, "Không công khai"));
        verify(shortlistRepository, never()).save(any());
    }

    @Test
    @DisplayName("S2-09 (Shortlist lỗi quyền sở hữu): Cập nhật/xóa Shortlist không tồn tại hoặc của Đối tác khác bị chặn 404")
    void s2_09_shortlistUpdateAndRemove_EnforcesPartnerOwnership() {
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partnerUser));
        when(shortlistRepository.findByPartnerUserIdAndProfileId(2L, 999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.updatePrivateNote("partner1@talentlink.demo", 999L, "Hack note"));
        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.removeFromShortlist("partner1@talentlink.demo", 999L));
    }

    // ==================== 4. YÊU CẦU PHỎNG VẤN & XỬ LÝ (3 TESTS) ====================

    @Test
    @DisplayName("S2-10 (Yêu cầu phỏng vấn): Gửi mới thông báo toàn bộ Admin; chặn thời gian quá khứ và trùng đang xử lý")
    void s2_10_createInterviewRequest_NotifiesAdminsAndBlocksPastOrDuplicate() {
        Company comp = new Company();
        comp.setUserId(2L);
        comp.setCompanyName("TalentTech VN");

        InterviewRequestFormDto validForm = new InterviewRequestFormDto();
        validForm.setPositionTitle("Java Backend Fresher");
        validForm.setInterviewMode("ONLINE");
        validForm.setProposedTime(LocalDateTime.now().plusDays(2));

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partnerUser));
        when(profileRepository.findById(100L)).thenReturn(Optional.of(publicProfile));
        when(companyRepository.findByUserId(2L)).thenReturn(Optional.of(comp));
        when(interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                2L, 100L, InterviewStatus.ACTIVE_STATUS_CODES)).thenReturn(false);
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest created = partnerInterviewService.createInterviewRequest("partner1@talentlink.demo", 100L, validForm);
        assertEquals("PENDING", created.getStatus());
        verify(mockNotificationService).notifyAllAdmins(
                eq(NotificationType.INTERVIEW_NEW), anyString(), anyString(), eq("/admin/interviews?status=PENDING"));

        // Chặn thời gian quá khứ
        InterviewRequestFormDto pastForm = new InterviewRequestFormDto();
        pastForm.setPositionTitle("Java");
        pastForm.setInterviewMode("ONLINE");
        pastForm.setProposedTime(LocalDateTime.now().minusMinutes(5));
        assertThrows(BusinessException.class,
                () -> partnerInterviewService.createInterviewRequest("partner1@talentlink.demo", 100L, pastForm));

        // Chặn gửi trùng khi đang xử lý
        when(interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                2L, 100L, InterviewStatus.ACTIVE_STATUS_CODES)).thenReturn(true);
        assertThrows(BusinessException.class,
                () -> partnerInterviewService.createInterviewRequest("partner1@talentlink.demo", 100L, validForm));
    }

    @Test
    @DisplayName("S2-11 (Luồng phỏng vấn chuẩn): Admin chuyển PENDING->FORWARDED, Sinh viên chấp nhận chốt lịch & tạo thông báo")
    void s2_11_interviewFullFlow_ForwardThenAcceptConfirmsScheduleAndNotifies() {
        LocalDateTime proposed = LocalDateTime.now().plusDays(4);
        InterviewRequest req = new InterviewRequest();
        req.setId(50L);
        req.setPartnerUserId(2L);
        req.setProfileId(100L);
        req.setCompanyName("TalentTech VN");
        req.setPositionTitle("Spring Boot Developer");
        req.setProposedTime(proposed);
        req.setStatus("PENDING");

        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(adminUser));
        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(studentUser));
        when(profileRepository.findById(100L)).thenReturn(Optional.of(publicProfile));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(publicProfile));
        when(interviewRequestRepository.findById(50L)).thenReturn(Optional.of(req));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        // Bước 1: Admin chuyển -> FORWARDED + báo Sinh viên
        InterviewRequest forwarded = interviewWorkflowService.forwardToStudent("admin@talentlink.demo", 50L, "Mời xác nhận");
        assertEquals("FORWARDED", forwarded.getStatus());
        verify(mockNotificationService).createNotification(
                eq(10L), eq(NotificationType.INTERVIEW_FORWARDED), anyString(), anyString(), eq("/me/interviews?status=FORWARDED"));

        // Bước 2: Sinh viên chấp nhận -> ACCEPTED + chốt scheduledAt + báo Đối tác
        InterviewRequest accepted = interviewWorkflowService.acceptByStudent("student01@talentlink.demo", 50L, "Em đồng ý");
        assertEquals("ACCEPTED", accepted.getStatus());
        assertEquals(proposed, accepted.getScheduledAt());
        verify(mockNotificationService).createNotification(
                eq(2L), eq(NotificationType.INTERVIEW_ACCEPTED), anyString(), anyString(), eq("/partner/interviews?status=ACCEPTED"));
    }

    @Test
    @DisplayName("S2-12 (Lỗi quyền & chuyển trạng thái sai phỏng vấn): Chặn SV phản hồi hộ người khác (403), chặn PENDING & hủy DECLINED")
    void s2_12_interviewErrors_PermissionAndInvalidTransitionsBlocked() {
        InterviewRequest otherStudentReq = new InterviewRequest();
        otherStudentReq.setId(60L);
        otherStudentReq.setProfileId(999L);
        otherStudentReq.setStatus("FORWARDED");

        InterviewRequest unforwardedReq = new InterviewRequest();
        unforwardedReq.setId(61L);
        unforwardedReq.setProfileId(100L);
        unforwardedReq.setStatus("PENDING");

        InterviewRequest declinedReq = new InterviewRequest();
        declinedReq.setId(62L);
        declinedReq.setProfileId(100L);
        declinedReq.setStatus("DECLINED");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(studentUser));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(adminUser));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(publicProfile));
        when(interviewRequestRepository.findById(60L)).thenReturn(Optional.of(otherStudentReq));
        when(interviewRequestRepository.findById(61L)).thenReturn(Optional.of(unforwardedReq));
        when(interviewRequestRepository.findById(62L)).thenReturn(Optional.of(declinedReq));

        // Lỗi quyền: SV thao tác yêu cầu của SV khác -> 403
        assertThrows(ForbiddenOperationException.class,
                () -> interviewWorkflowService.declineByStudent("student01@talentlink.demo", 60L, "Lý do"));
        // Chuyển trạng thái sai: SV trả lời yêu cầu chưa được Admin chuyển (PENDING)
        assertThrows(BusinessException.class,
                () -> interviewWorkflowService.acceptByStudent("student01@talentlink.demo", 61L, null));
        // Chuyển trạng thái sai: Admin hủy yêu cầu đã DECLINED
        assertThrows(BusinessException.class,
                () -> interviewWorkflowService.cancelByAdmin("admin@talentlink.demo", 62L, "Hủy"));
    }

    // ==================== 5. THÔNG BÁO (2 TESTS) ====================

    @Test
    @DisplayName("S2-13 (Thông báo & lỗi quyền): Mở thông báo chính chủ đánh dấu đã đọc; mở thông báo người khác bị chặn 403")
    void s2_13_notificationOpen_MarksReadForOwnerAndForbidsOtherUser() {
        Notification own = new Notification();
        own.setId(1L);
        own.setUserId(10L);
        own.setTargetUrl("/me/profile");
        own.setRead(false);

        Notification others = new Notification();
        others.setId(2L);
        others.setUserId(99L);
        others.setTargetUrl("/partner/interviews");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(studentUser));
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(own));
        when(notificationRepository.findById(2L)).thenReturn(Optional.of(others));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("/me/profile", realNotificationService.openAndMarkAsRead("student01@talentlink.demo", 1L));
        assertTrue(own.isRead());
        assertNotNull(own.getReadAt());

        assertThrows(ForbiddenOperationException.class,
                () -> realNotificationService.openAndMarkAsRead("student01@talentlink.demo", 2L));
    }

    @Test
    @DisplayName("S2-14 (Thông báo): Lọc chỉ thông báo chưa đọc, đếm số chưa đọc và Đọc tất cả")
    void s2_14_notificationFilterUnreadAndMarkAllAsRead() {
        Notification unread = new Notification();
        unread.setId(10L);
        unread.setUserId(10L);
        unread.setRead(false);

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(studentUser));
        when(notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(eq(10L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(unread)));
        when(notificationRepository.countByUserIdAndReadFalse(10L)).thenReturn(1L);
        when(notificationRepository.markAllAsReadByUserId(eq(10L), any(LocalDateTime.class))).thenReturn(1);

        Page<Notification> unreadPage = realNotificationService.listNotifications("student01@talentlink.demo", true, 0, 10);
        assertEquals(1, unreadPage.getTotalElements());
        assertFalse(unreadPage.getContent().get(0).isRead());
        assertEquals(1L, realNotificationService.countUnreadByEmail("student01@talentlink.demo"));
        assertEquals(1, realNotificationService.markAllAsRead("student01@talentlink.demo"));
    }
}
