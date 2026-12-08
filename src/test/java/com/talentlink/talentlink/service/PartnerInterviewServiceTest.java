package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.InterviewRequestFormDto;
import com.talentlink.talentlink.dto.PartnerInterviewViewDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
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

/**
 * Unit test cho PartnerInterviewService (Task T4E7AB4 — Đối tác gửi yêu cầu phỏng vấn).
 */
@ExtendWith(MockitoExtension.class)
class PartnerInterviewServiceTest {

    @Mock
    private InterviewRequestRepository interviewRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private AvatarService avatarService;

    private PartnerInterviewService interviewService;
    private User partner;
    private Profile publicProfile;

    @BeforeEach
    void setUp() {
        interviewService = new PartnerInterviewService(
                interviewRequestRepository,
                userRepository,
                profileRepository,
                companyRepository,
                avatarService);

        partner = new User();
        partner.setId(20L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("Trần Tuyển Dụng");
        partner.setRole("PARTNER");

        publicProfile = new Profile();
        publicProfile.setId(101L);
        publicProfile.setUserId(10L);
        publicProfile.setApprovalStatus("APPROVED");
        publicProfile.setVisibility("PUBLIC");
        publicProfile.setOpenToWork(true);
        publicProfile.setHeadline("Java Backend Fresher");
    }

    @Test
    @DisplayName("T4E7AB4-1: Gửi yêu cầu phỏng vấn hợp lệ (Online/Offline, thời gian sau hiện tại) lưu trạng thái PENDING")
    void createInterviewRequest_ValidForm_SavesPendingRequest() {
        Company company = new Company();
        company.setId(1L);
        company.setUserId(20L);
        company.setCompanyName("Rikkei Software");

        InterviewRequestFormDto form = new InterviewRequestFormDto();
        form.setPositionTitle("Java Backend Fresher");
        form.setInterviewMode("ONLINE");
        form.setProposedTime(LocalDateTime.now().plusDays(2));
        form.setNote("Phỏng vấn kỹ thuật qua Google Meet 45 phút");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(publicProfile));
        when(interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                20L, 101L, InterviewStatus.ACTIVE_STATUS_CODES)).thenReturn(false);
        when(companyRepository.findByUserId(20L)).thenReturn(Optional.of(company));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest saved = interviewService.createInterviewRequest("partner1@talentlink.demo", 101L, form);

        assertNotNull(saved);
        assertEquals(20L, saved.getPartnerUserId());
        assertEquals(101L, saved.getProfileId());
        assertEquals("Rikkei Software", saved.getCompanyName());
        assertEquals("Java Backend Fresher", saved.getPositionTitle());
        assertEquals("ONLINE", saved.getInterviewMode());
        assertEquals("PENDING", saved.getStatus());
        verify(interviewRequestRepository).save(any(InterviewRequest.class));
    }

    @Test
    @DisplayName("T4E7AB4-2: Chặn gửi yêu cầu khi thời gian đề xuất ở quá khứ hoặc trước hiện tại")
    void createInterviewRequest_PastProposedTime_ThrowsBusinessException() {
        InterviewRequestFormDto form = new InterviewRequestFormDto();
        form.setPositionTitle("Java Backend");
        form.setInterviewMode("OFFLINE");
        form.setProposedTime(LocalDateTime.now().minusHours(1));

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(publicProfile));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interviewService.createInterviewRequest("partner1@talentlink.demo", 101L, form));

        assertTrue(ex.getMessage().contains("sau thời điểm hiện tại"));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB4-3: Không cho gửi mới khi đã có yêu cầu đang xử lý cho cùng ứng viên")
    void createInterviewRequest_ActiveRequestExists_ThrowsBusinessException() {
        InterviewRequestFormDto form = new InterviewRequestFormDto();
        form.setPositionTitle("Spring Boot Intern");
        form.setInterviewMode("ONLINE");
        form.setProposedTime(LocalDateTime.now().plusDays(3));

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(publicProfile));
        when(interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                20L, 101L, InterviewStatus.ACTIVE_STATUS_CODES)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interviewService.createInterviewRequest("partner1@talentlink.demo", 101L, form));

        assertTrue(ex.getMessage().contains("đang xử lý"));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB4-4: Chặn gửi yêu cầu phỏng vấn tới hồ sơ KHÔNG công khai (404)")
    void createInterviewRequest_NonPublicProfile_ThrowsResourceNotFound() {
        Profile draftProfile = new Profile();
        draftProfile.setId(102L);
        draftProfile.setApprovalStatus("DRAFT");
        draftProfile.setVisibility("PRIVATE");
        draftProfile.setOpenToWork(false);

        InterviewRequestFormDto form = new InterviewRequestFormDto();
        form.setPositionTitle("Backend Intern");
        form.setInterviewMode("ONLINE");
        form.setProposedTime(LocalDateTime.now().plusDays(1));

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(102L)).thenReturn(Optional.of(draftProfile));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.createInterviewRequest("partner1@talentlink.demo", 102L, form));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB4-5: Đối tác xem danh sách yêu cầu phỏng vấn của mình kèm trạng thái và phân trang")
    void listMyInterviewRequests_ReturnsPaginatedViewsWithStatus() {
        InterviewRequest req = new InterviewRequest();
        req.setId(7L);
        req.setPartnerUserId(20L);
        req.setProfileId(101L);
        req.setPositionTitle("Java Fresher");
        req.setInterviewMode("OFFLINE");
        req.setProposedTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        req.setNote("Phỏng vấn tại tầng 12 tòa nhà Handico");
        req.setStatus("PENDING");
        req.setCreatedAt(LocalDateTime.of(2026, 12, 8, 18, 30));
        req.setUpdatedAt(LocalDateTime.of(2026, 12, 8, 18, 30));

        User student = new User();
        student.setId(10L);
        student.setFullName("Lê Hoàng Nam");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(interviewRequestRepository.findByPartnerUserIdOrderByCreatedAtDescIdDesc(eq(20L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(req), PageRequest.of(0, 8), 1));
        when(profileRepository.findAllById(List.of(101L))).thenReturn(List.of(publicProfile));
        when(userRepository.findAllById(List.of(10L))).thenReturn(List.of(student));
        when(avatarService.extractInitialFromName("Lê Hoàng Nam")).thenReturn("N");

        Page<PartnerInterviewViewDto> page = interviewService
                .listMyInterviewRequests("partner1@talentlink.demo", "ALL", 0, 8);

        assertEquals(1, page.getTotalElements());
        PartnerInterviewViewDto dto = page.getContent().get(0);
        assertEquals("Lê Hoàng Nam", dto.getCandidateFullName());
        assertEquals("Java Fresher", dto.getPositionTitle());
        assertEquals("PENDING", dto.getStatus());
        assertEquals("Đã gửi (Chờ chuyển)", dto.getStatusLabel());
        assertEquals("Trực tiếp tại văn phòng (Offline)", dto.getInterviewModeLabel());
    }

    @Test
    @DisplayName("T4E7AB4-6: Hủy yêu cầu PENDING của chính mình thành công; chặn hủy yêu cầu của Đối tác khác")
    void cancelMyPendingRequest_OwnerSucceedsAndOtherPartnerForbidden() {
        InterviewRequest ownPending = new InterviewRequest();
        ownPending.setId(10L);
        ownPending.setPartnerUserId(20L);
        ownPending.setStatus("PENDING");

        InterviewRequest otherPartnerReq = new InterviewRequest();
        otherPartnerReq.setId(11L);
        otherPartnerReq.setPartnerUserId(99L);
        otherPartnerReq.setStatus("PENDING");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(interviewRequestRepository.findById(10L)).thenReturn(Optional.of(ownPending));
        when(interviewRequestRepository.findById(11L)).thenReturn(Optional.of(otherPartnerReq));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest cancelled = interviewService.cancelMyPendingRequest("partner1@talentlink.demo", 10L);
        assertEquals("CANCELLED", cancelled.getStatus());

        assertThrows(ForbiddenOperationException.class,
                () -> interviewService.cancelMyPendingRequest("partner1@talentlink.demo", 11L));
    }
}
