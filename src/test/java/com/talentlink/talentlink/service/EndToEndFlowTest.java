package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.InterviewRequestFormDto;
import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.StudentRegisterDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.repository.CertificateRepository;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.NotificationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileReviewLogRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ProjectRepository;
import com.talentlink.talentlink.repository.ShortlistRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Kiểm thử tự động chuỗi nghiệp vụ xuyên suốt 9 bước (Task T4E7ABC — docs/test-cases/e2e-full-flow.md):
 * Sinh viên đăng ký -> Làm hồ sơ -> Gửi duyệt -> Admin duyệt -> Đối tác tìm thấy
 * -> Shortlist -> Gửi yêu cầu phỏng vấn -> Admin chuyển -> Sinh viên chấp nhận (chốt lịch hẹn)
 * kèm xác minh hệ thống Thông báo xuyên suốt cả 3 vai trò.
 */
@ExtendWith(MockitoExtension.class)
class EndToEndFlowTest {

    @Mock private UserRepository userRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private EducationRepository educationRepository;
    @Mock private ProfileSkillRepository profileSkillRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private CertificateRepository certificateRepository;
    @Mock private ProfileReviewLogRepository reviewLogRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private ShortlistRepository shortlistRepository;
    @Mock private InterviewRequestRepository interviewRequestRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AvatarService avatarService;
    @Mock private ProfilePreviewService profilePreviewService;

    @Test
    @DisplayName("E2E-FULL: Chạy xuyên suốt 9 bước Sinh viên đăng ký -> Hồ sơ -> Duyệt -> Tìm -> Shortlist -> Phỏng vấn -> Chấp nhận chốt lịch")
    @SuppressWarnings("unchecked")
    void fullEndToEndHiringJourney_All9StepsAndNotificationsSucceed() {
        // Kho lưu trữ in-memory nhẹ để mô phỏng trạng thái liên thông giữa 9 bước
        AtomicLong idGen = new AtomicLong(100L);
        List<Notification> storedNotifications = new ArrayList<>();
        List<ShortlistItem> storedShortlist = new ArrayList<>();
        List<InterviewRequest> storedInterviews = new ArrayList<>();

        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@talentlink.demo");
        admin.setFullName("Quản Trị Viên");
        admin.setRole("ADMIN");

        User partner = new User();
        partner.setId(2L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("HR Rikkei");
        partner.setRole("PARTNER");

        Company company = new Company();
        company.setId(10L);
        company.setUserId(2L);
        company.setCompanyName("Rikkei Software Demo");

        final User[] studentHolder = new User[1];
        final Profile[] profileHolder = new Profile[1];

        // Khởi tạo các Service thật liên kết với nhau
        NotificationService notificationService = new NotificationService(notificationRepository, userRepository);
        StudentRegistrationService registrationService = new StudentRegistrationService(
                userRepository, profileRepository, new BCryptPasswordEncoder());
        ProfileCompletenessService completenessService = new ProfileCompletenessService();
        MyProfileService myProfileService = new MyProfileService(userRepository, profileRepository);
        ProfileWorkflowService workflowService = new ProfileWorkflowService(
                profileRepository, myProfileService, educationRepository,
                profileSkillRepository, projectRepository, certificateRepository, completenessService);
        AdminReviewService adminReviewService = new AdminReviewService(
                profileRepository, userRepository, reviewLogRepository,
                workflowService, profilePreviewService, notificationService);
        PartnerCandidateSearchService searchService = new PartnerCandidateSearchService(
                profileRepository, userRepository, profileSkillRepository,
                skillRepository, avatarService, profilePreviewService);
        PartnerShortlistService shortlistService = new PartnerShortlistService(
                shortlistRepository, userRepository, profileRepository,
                profileSkillRepository, skillRepository, avatarService);
        PartnerInterviewService partnerInterviewService = new PartnerInterviewService(
                interviewRequestRepository, userRepository, profileRepository,
                companyRepository, avatarService, notificationService);
        InterviewWorkflowService interviewWorkflowService = new InterviewWorkflowService(
                interviewRequestRepository, userRepository, profileRepository,
                avatarService, notificationService);

        // Stubbing kho lưu trữ liên thông
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) u.setId(10L);
            studentHolder[0] = u;
            return u;
        });
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> {
            Profile p = inv.getArgument(0);
            if (p.getId() == null) p.setId(100L);
            profileHolder[0] = p;
            return p;
        });
        when(userRepository.findByEmailIgnoreCase("giabao.e2e@talentlink.demo"))
                .thenAnswer(inv -> Optional.ofNullable(studentHolder[0]));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(userRepository.findByRoleIgnoreCaseAndLockedFalse("ADMIN")).thenReturn(List.of(admin));
        when(profileRepository.findByUserId(10L)).thenAnswer(inv -> Optional.ofNullable(profileHolder[0]));
        when(profileRepository.findById(100L)).thenAnswer(inv -> Optional.ofNullable(profileHolder[0]));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            if (n.getId() == null) {
                n.setId(idGen.incrementAndGet());
                storedNotifications.add(n);
            }
            return n;
        });
        when(notificationRepository.findById(any(Long.class))).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return storedNotifications.stream().filter(n -> id.equals(n.getId())).findFirst();
        });

        // ===== BƯỚC 1: SINH VIÊN ĐĂNG KÝ =====
        StudentRegisterDto registerDto = new StudentRegisterDto();
        registerDto.setFullName("Trần Gia Bảo");
        registerDto.setEmail("giabao.e2e@talentlink.demo");
        registerDto.setPassword("123456aA@");
        registerDto.setConfirmPassword("123456aA@");
        User registeredStudent = registrationService.registerStudent(registerDto);

        assertEquals("STUDENT", registeredStudent.getRole());
        assertNotNull(profileHolder[0]);
        assertEquals("DRAFT", profileHolder[0].getApprovalStatus());
        assertEquals("PRIVATE", profileHolder[0].getVisibility());

        // ===== BƯỚC 2: LÀM HỒ SƠ (Thông tin cơ bản + Avatar + Học vấn + 3 Kỹ năng + Dự án = 90%) =====
        registeredStudent.setPhone("0912345678");
        profileHolder[0].setHeadline("Java Backend Fresher");
        profileHolder[0].setLocation("Hà Nội");
        profileHolder[0].setDateOfBirth(LocalDate.of(2004, 5, 15));
        profileHolder[0].setBio("Sinh viên năm cuối Kỹ thuật Phần mềm, đam mê Spring Boot.");
        profileHolder[0].setAvatarUrl("/avatars/giabao.png");

        when(educationRepository.findByProfileIdOrderByStartDateDescIdDesc(100L))
                .thenReturn(List.of(new com.talentlink.talentlink.entity.Education()));
        when(profileSkillRepository.findByProfileId(100L)).thenReturn(List.of(
                new com.talentlink.talentlink.entity.ProfileSkill(),
                new com.talentlink.talentlink.entity.ProfileSkill(),
                new com.talentlink.talentlink.entity.ProfileSkill()));
        when(projectRepository.countByProfileId(100L)).thenReturn(1L);
        when(certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(100L))
                .thenReturn(Collections.emptyList());

        ProfileCompletenessDto completeness = completenessService.calculate(
                registeredStudent, profileHolder[0], 1, 3, 1, 0);
        assertEquals(90, completeness.getPercentage());

        // ===== BƯỚC 3: SINH VIÊN GỬI DUYỆT (DRAFT -> PENDING) =====
        Profile submitted = workflowService.submitForApproval("giabao.e2e@talentlink.demo");
        assertEquals("PENDING", submitted.getApprovalStatus());
        assertEquals(90, submitted.getCompletenessScore());

        // ===== BƯỚC 4: ADMIN DUYỆT HỒ SƠ (PENDING -> APPROVED / PUBLIC) + THÔNG BÁO SINH VIÊN =====
        when(reviewLogRepository.save(any(ProfileReviewLog.class))).thenAnswer(inv -> inv.getArgument(0));
        ProfileReviewLog reviewLog = adminReviewService.approveProfile(
                100L, "admin@talentlink.demo", "Hồ sơ đầy đủ, đạt chuẩn công khai.");

        assertEquals("APPROVED", reviewLog.getDecision());
        assertEquals("APPROVED", profileHolder[0].getApprovalStatus());
        assertEquals("PUBLIC", profileHolder[0].getVisibility());
        assertTrue(profileHolder[0].isOpenToWork());
        assertEquals(1, storedNotifications.size());
        assertEquals("PROFILE_APPROVED", storedNotifications.get(0).getType());

        // ===== BƯỚC 5: ĐỐI TÁC TÌM THẤY ỨNG VIÊN & XEM CHI TIẾT (ẨN EMAIL/SĐT) =====
        when(profileRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(profileHolder[0]), PageRequest.of(0, 9), 1));
        when(userRepository.findAllById(List.of(10L))).thenReturn(List.of(registeredStudent));
        when(profileSkillRepository.findByProfileIdIn(List.of(100L))).thenReturn(List.of());
        when(avatarService.extractInitialFromName("Trần Gia Bảo")).thenReturn("B");

        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setKeyword("Java");
        filter.setSortBy("completeness");
        Page<CandidateCardDto> foundPage = searchService.searchPublicCandidates(filter);
        assertEquals(1, foundPage.getTotalElements());
        assertEquals("Trần Gia Bảo", foundPage.getContent().get(0).getFullName());

        when(profilePreviewService.getProfilePreviewById(100L)).thenReturn(new ProfilePreviewDto(
                100L, "Trần Gia Bảo", "/avatars/giabao.png", "B", LocalDate.of(2004, 5, 15),
                "Java Backend Fresher", "Hà Nội", profileHolder[0].getBio(), 0,
                "PUBLIC", true, "APPROVED", List.of(), Collections.emptyMap(), List.of(), List.of()));
        ProfilePreviewDto publicDetail = searchService.getPublicCandidateDetail(100L);
        assertEquals("Trần Gia Bảo", publicDetail.getFullName());

        // ===== BƯỚC 6: ĐỐI TÁC THÊM SHORTLIST KÈM GHI CHÚ RIÊNG & CHẶN THÊM TRÙNG =====
        when(shortlistRepository.existsByPartnerUserIdAndProfileId(2L, 100L))
                .thenAnswer(inv -> storedShortlist.stream().anyMatch(s -> s.getProfileId().equals(100L)));
        when(shortlistRepository.save(any(ShortlistItem.class))).thenAnswer(inv -> {
            ShortlistItem s = inv.getArgument(0);
            s.setId(idGen.incrementAndGet());
            storedShortlist.add(s);
            return s;
        });

        ShortlistItem shortlisted = shortlistService.addToShortlist(
                "partner1@talentlink.demo", 100L, "Ứng viên Java xuất sắc, ưu tiên phỏng vấn");
        assertEquals("Ứng viên Java xuất sắc, ưu tiên phỏng vấn", shortlisted.getPrivateNote());
        assertThrows(BusinessException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 100L, "Thêm trùng"));

        // ===== BƯỚC 7: ĐỐI TÁC GỬI YÊU CẦU PHỎNG VẤN (PENDING) + THÔNG BÁO ADMIN =====
        when(companyRepository.findByUserId(2L)).thenReturn(Optional.of(company));
        when(interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                2L, 100L, InterviewStatus.ACTIVE_STATUS_CODES))
                .thenAnswer(inv -> storedInterviews.stream().anyMatch(r -> InterviewStatus.ACTIVE_STATUS_CODES.contains(r.getStatus())));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> {
            InterviewRequest r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(idGen.incrementAndGet());
                storedInterviews.add(r);
            }
            return r;
        });
        when(interviewRequestRepository.findById(any(Long.class))).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return storedInterviews.stream().filter(r -> id.equals(r.getId())).findFirst();
        });

        LocalDateTime proposedTime = LocalDateTime.now().plusDays(5);
        InterviewRequestFormDto interviewForm = new InterviewRequestFormDto();
        interviewForm.setPositionTitle("Java Backend Fresher");
        interviewForm.setInterviewMode("ONLINE");
        interviewForm.setProposedTime(proposedTime);
        interviewForm.setNote("Phỏng vấn kỹ thuật qua Google Meet");

        InterviewRequest createdReq = partnerInterviewService.createInterviewRequest(
                "partner1@talentlink.demo", 100L, interviewForm);
        assertEquals("PENDING", createdReq.getStatus());
        assertEquals(2, storedNotifications.size());
        assertEquals("INTERVIEW_NEW", storedNotifications.get(1).getType());

        // Chặn gửi trùng khi đang xử lý
        assertThrows(BusinessException.class,
                () -> partnerInterviewService.createInterviewRequest("partner1@talentlink.demo", 100L, interviewForm));

        // ===== BƯỚC 8: ADMIN CHUYỂN YÊU CẦU CHO SINH VIÊN (PENDING -> FORWARDED) + THÔNG BÁO SINH VIÊN =====
        InterviewRequest forwardedReq = interviewWorkflowService.forwardToStudent(
                "admin@talentlink.demo", createdReq.getId(), "Mời sinh viên xác nhận lịch hẹn");
        assertEquals("FORWARDED", forwardedReq.getStatus());
        assertEquals(3, storedNotifications.size());
        assertEquals("INTERVIEW_FORWARDED", storedNotifications.get(2).getType());

        // ===== BƯỚC 9: SINH VIÊN CHẤP NHẬN & CHỐT LỊCH HẸN (FORWARDED -> ACCEPTED) + THÔNG BÁO ĐỐI TÁC =====
        InterviewRequest acceptedReq = interviewWorkflowService.acceptByStudent(
                "giabao.e2e@talentlink.demo", createdReq.getId(), "Em xác nhận tham gia đúng giờ!");
        assertEquals("ACCEPTED", acceptedReq.getStatus());
        assertEquals(proposedTime, acceptedReq.getScheduledAt());
        assertEquals(4, storedNotifications.size());
        assertEquals("INTERVIEW_ACCEPTED", storedNotifications.get(3).getType());

        // Đối tác mở thông báo chốt lịch -> tự động đánh dấu đã đọc & chuyển về đúng trang /partner/interviews?status=ACCEPTED
        Notification partnerNotif = storedNotifications.get(3);
        String redirectUrl = notificationService.openAndMarkAsRead("partner1@talentlink.demo", partnerNotif.getId());
        assertEquals("/partner/interviews?status=ACCEPTED", redirectUrl);
        assertTrue(partnerNotif.isRead());
    }
}
