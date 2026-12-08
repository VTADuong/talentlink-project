package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.repository.CertificateRepository;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ProjectRepository;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit Test cho luồng gửi duyệt & rút công khai hồ sơ sinh viên (Task T4E7AAE):
 * - Chuỗi trạng thái: Riêng tư (DRAFT) → Chờ duyệt (PENDING) → Công khai (APPROVED) / Bị từ chối (REJECTED).
 * - Kiểm tra điều kiện gửi duyệt (>= 60% và >= 3 kỹ năng).
 * - Rút về Riêng tư bất kỳ lúc nào; Bị từ chối sửa xong gửi lại; Chuyển sai thứ tự bị chặn.
 */
@ExtendWith(MockitoExtension.class)
class ProfileWorkflowServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private MyProfileService myProfileService;

    @Mock
    private EducationRepository educationRepository;

    @Mock
    private ProfileSkillRepository profileSkillRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private CertificateRepository certificateRepository;

    private ProfileCompletenessService completenessService;
    private ProfileWorkflowService workflowService;

    @BeforeEach
    void setUp() {
        completenessService = new ProfileCompletenessService();
        workflowService = new ProfileWorkflowService(
                profileRepository,
                myProfileService,
                educationRepository,
                profileSkillRepository,
                projectRepository,
                certificateRepository,
                completenessService
        );
    }

    @Test
    @DisplayName("T4E7AAE-1: Gửi duyệt thành công từ Riêng tư (DRAFT) -> Chờ duyệt (PENDING) khi >= 60% và >= 3 kỹ năng")
    void submitForApproval_FromDraftMeetsCriteria_TransitionsToPending() {
        User user = buildCompleteUser();
        Profile profile = buildBasicProfile("DRAFT");

        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(user);
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(profile);
        when(educationRepository.findByProfileIdOrderByStartDateDescIdDesc(1L)).thenReturn(List.of(new Education()));
        when(profileSkillRepository.findByProfileId(1L)).thenReturn(List.of(new ProfileSkill(), new ProfileSkill(), new ProfileSkill()));
        when(projectRepository.countByProfileId(1L)).thenReturn(0L);
        when(certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(1L)).thenReturn(Collections.emptyList());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        // 25% (cơ bản) + 15% (học vấn) + 20% (3 kỹ năng) = 60% và 3 kỹ năng -> Hợp lệ
        Profile submitted = workflowService.submitForApproval("student01@talentlink.demo");

        assertEquals("PENDING", submitted.getApprovalStatus());
        assertEquals("PRIVATE", submitted.getVisibility());
        assertFalse(submitted.isOpenToWork());
        assertNotNull(submitted.getSubmittedAt());
    }

    @Test
    @DisplayName("T4E7AAE-2: Chặn gửi duyệt khi hoàn thiện < 60% (dù có đủ 3 kỹ năng)")
    void submitForApproval_BelowSixtyPercent_ThrowsBusinessException() {
        User user = new User();
        user.setFullName("Sinh Viên Thiếu Thông Tin");
        Profile profile = new Profile();
        profile.setId(1L);
        profile.setApprovalStatus("DRAFT");

        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(user);
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(profile);
        when(educationRepository.findByProfileIdOrderByStartDateDescIdDesc(1L)).thenReturn(Collections.emptyList());
        when(profileSkillRepository.findByProfileId(1L)).thenReturn(List.of(new ProfileSkill(), new ProfileSkill(), new ProfileSkill()));
        when(projectRepository.countByProfileId(1L)).thenReturn(0L);
        when(certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(1L)).thenReturn(Collections.emptyList());

        // Chỉ có 20% (3 kỹ năng) < 60%
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workflowService.submitForApproval("student01@talentlink.demo"));

        assertTrue(ex.getMessage().contains("60%"));
        verify(profileRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AAE-3: Chặn gửi duyệt khi có < 3 kỹ năng (dù hoàn thiện >= 60%)")
    void submitForApproval_LessThanThreeSkills_ThrowsBusinessException() {
        User user = buildCompleteUser();
        Profile profile = buildBasicProfile("DRAFT");
        profile.setAvatarUrl("/avatars/demo.png");

        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(user);
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(profile);
        when(educationRepository.findByProfileIdOrderByStartDateDescIdDesc(1L)).thenReturn(List.of(new Education()));
        when(profileSkillRepository.findByProfileId(1L)).thenReturn(List.of(new ProfileSkill(), new ProfileSkill())); // Chỉ 2 kỹ năng
        when(projectRepository.countByProfileId(1L)).thenReturn(1L);
        when(certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(1L)).thenReturn(Collections.emptyList());

        // 25% + 10% + 15% + 10% + 20% = 80% >= 60%, nhưng chỉ có 2 kỹ năng < 3 -> Phải chặn!
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workflowService.submitForApproval("student01@talentlink.demo"));

        assertTrue(ex.getMessage().contains("3 kỹ năng"));
        verify(profileRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AAE-4: Hồ sơ Bị từ chối (REJECTED) sửa xong được gửi duyệt lại (REJECTED -> PENDING)")
    void submitForApproval_FromRejected_ResubmitsAndClearsRejectionReason() {
        User user = buildCompleteUser();
        Profile profile = buildBasicProfile("REJECTED");
        profile.setRejectionReason("Cần bổ sung mô tả chi tiết dự án.");

        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(user);
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(profile);
        when(educationRepository.findByProfileIdOrderByStartDateDescIdDesc(1L)).thenReturn(List.of(new Education()));
        when(profileSkillRepository.findByProfileId(1L)).thenReturn(List.of(new ProfileSkill(), new ProfileSkill(), new ProfileSkill()));
        when(projectRepository.countByProfileId(1L)).thenReturn(1L);
        when(certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(1L)).thenReturn(Collections.emptyList());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        Profile resubmitted = workflowService.submitForApproval("student01@talentlink.demo");

        assertEquals("PENDING", resubmitted.getApprovalStatus());
        assertNull(resubmitted.getRejectionReason());
    }

    @Test
    @DisplayName("T4E7AAE-5: Chặn chuyển sai thứ tự — Không được gửi duyệt khi đang Chờ duyệt hoặc đã Công khai")
    void submitForApproval_WhenAlreadyPendingOrApproved_ThrowsBusinessException() {
        User user = buildCompleteUser();
        Profile pendingProfile = buildBasicProfile("PENDING");
        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(user);
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(pendingProfile);

        assertThrows(BusinessException.class,
                () -> workflowService.submitForApproval("student01@talentlink.demo"));

        Profile approvedProfile = buildBasicProfile("APPROVED");
        when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(approvedProfile);

        assertThrows(BusinessException.class,
                () -> workflowService.submitForApproval("student01@talentlink.demo"));
    }

    @Test
    @DisplayName("T4E7AAE-6: Sinh viên rút hồ sơ về Riêng tư (DRAFT) thành công từ Công khai, Chờ duyệt và Bị từ chối")
    void withdrawToPrivate_FromPendingApprovedOrRejected_TransitionsToDraftPrivate() {
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        for (String status : List.of("PENDING", "APPROVED", "REJECTED")) {
            Profile profile = buildBasicProfile(status);
            profile.setVisibility("PUBLIC");
            profile.setOpenToWork(true);
            when(myProfileService.getOrCreateMyProfile("student01@talentlink.demo")).thenReturn(profile);

            Profile withdrawn = workflowService.withdrawToPrivate("student01@talentlink.demo");

            assertEquals("DRAFT", withdrawn.getApprovalStatus());
            assertEquals("PRIVATE", withdrawn.getVisibility());
            assertFalse(withdrawn.isOpenToWork());
        }
    }

    @Test
    @DisplayName("T4E7AAE-7: Kiểm tra State Machine chặn mọi bước chuyển trạng thái sai thứ tự")
    void validateTransition_InvalidOrderTransitions_ThrowsBusinessException() {
        // Nhảy cóc Riêng tư -> Công khai
        assertThrows(BusinessException.class,
                () -> workflowService.validateTransition(ProfileApprovalStatus.DRAFT, ProfileApprovalStatus.APPROVED));
        // Nhảy cóc Riêng tư -> Bị từ chối
        assertThrows(BusinessException.class,
                () -> workflowService.validateTransition(ProfileApprovalStatus.DRAFT, ProfileApprovalStatus.REJECTED));
        // Nhảy cóc Bị từ chối -> Công khai (bắt buộc qua Chờ duyệt)
        assertThrows(BusinessException.class,
                () -> workflowService.validateTransition(ProfileApprovalStatus.REJECTED, ProfileApprovalStatus.APPROVED));
        // Chuyển ngược Công khai -> Chờ duyệt
        assertThrows(BusinessException.class,
                () -> workflowService.validateTransition(ProfileApprovalStatus.APPROVED, ProfileApprovalStatus.PENDING));
    }

    private User buildCompleteUser() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Vũ Thị Ánh Dương");
        user.setPhone("0901234567");
        return user;
    }

    private Profile buildBasicProfile(String approvalStatus) {
        Profile profile = new Profile();
        profile.setId(1L);
        profile.setUserId(1L);
        profile.setDateOfBirth(LocalDate.of(2004, 5, 15));
        profile.setHeadline("Java Backend Fresher");
        profile.setLocation("Hà Nội");
        profile.setBio("Sinh viên năm cuối chuyên ngành Kỹ thuật Phần mềm.");
        profile.setApprovalStatus(approvalStatus);
        return profile;
    }
}
