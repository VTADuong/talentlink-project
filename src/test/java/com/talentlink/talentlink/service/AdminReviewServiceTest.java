package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileReviewLogRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/**
 * Unit Test cho Quản trị duyệt hồ sơ (/admin/reviews — Task T4E7AAF):
 * - Hàng chờ duyệt phân trang.
 * - Duyệt hồ sơ -> Công khai + lưu lịch sử duyệt (ai, lúc nào, kết quả, ghi chú).
 * - Từ chối hồ sơ -> bắt buộc ghi lý do, lưu lý do lên hồ sơ (sinh viên thấy trên /me/profile) + lưu lịch sử.
 */
@ExtendWith(MockitoExtension.class)
class AdminReviewServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileReviewLogRepository reviewLogRepository;

    @Mock
    private ProfileWorkflowService profileWorkflowService;

    @Mock
    private ProfilePreviewService profilePreviewService;

    @InjectMocks
    private AdminReviewService adminReviewService;

    @Test
    @DisplayName("T4E7AAF-1: Duyệt hồ sơ PENDING -> chuyển sang Công khai (APPROVED) và lưu đầy đủ lịch sử duyệt")
    void approveProfile_PendingProfile_MarksPublicAndSavesReviewLog() {
        Profile pending = new Profile();
        pending.setId(10L);
        pending.setUserId(2L);
        pending.setApprovalStatus("PENDING");
        pending.setRejectionReason("Lý do cũ");

        User admin = new User();
        admin.setId(1L);
        admin.setFullName("Quản Trị Viên Demo");
        admin.setEmail("admin@talentlink.demo");

        when(profileRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(reviewLogRepository.save(any(ProfileReviewLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileReviewLog savedLog = adminReviewService.approveProfile(10L, "admin@talentlink.demo", "Hồ sơ chất lượng tốt.");

        assertEquals("APPROVED", pending.getApprovalStatus());
        assertEquals("PUBLIC", pending.getVisibility());
        assertTrue(pending.isOpenToWork());
        assertNull(pending.getRejectionReason());
        assertNotNull(pending.getApprovedAt());

        assertEquals(10L, savedLog.getProfileId());
        assertEquals(1L, savedLog.getReviewerId());
        assertEquals("Quản Trị Viên Demo", savedLog.getReviewerName());
        assertEquals("admin@talentlink.demo", savedLog.getReviewerEmail());
        assertEquals("APPROVED", savedLog.getDecision());
        assertEquals("Hồ sơ chất lượng tốt.", savedLog.getReason());
        assertNotNull(savedLog.getReviewedAt());
    }

    @Test
    @DisplayName("T4E7AAF-2: Từ chối hồ sơ PENDING có lý do -> chuyển sang REJECTED, lưu lý do trên hồ sơ và lịch sử duyệt")
    void rejectProfile_WithValidReason_MarksRejectedSavesReasonAndReviewLog() {
        Profile pending = new Profile();
        pending.setId(10L);
        pending.setUserId(2L);
        pending.setApprovalStatus("PENDING");

        User admin = new User();
        admin.setId(1L);
        admin.setFullName("Quản Trị Viên Demo");
        admin.setEmail("admin@talentlink.demo");

        when(profileRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(reviewLogRepository.save(any(ProfileReviewLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileReviewLog savedLog = adminReviewService.rejectProfile(
                10L, "admin@talentlink.demo", "Link GitHub dự án bị lỗi 404, vui lòng cập nhật lại.");

        assertEquals("REJECTED", pending.getApprovalStatus());
        assertEquals("PRIVATE", pending.getVisibility());
        assertFalse(pending.isOpenToWork());
        assertEquals("Link GitHub dự án bị lỗi 404, vui lòng cập nhật lại.", pending.getRejectionReason());

        assertEquals("REJECTED", savedLog.getDecision());
        assertEquals("Link GitHub dự án bị lỗi 404, vui lòng cập nhật lại.", savedLog.getReason());
        assertEquals("admin@talentlink.demo", savedLog.getReviewerEmail());
    }

    @Test
    @DisplayName("T4E7AAF-3: Từ chối hồ sơ (Trường hợp lỗi): Bỏ trống lý do bị chặn BusinessException")
    void rejectProfile_BlankReason_ThrowsBusinessExceptionWithoutSaving() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminReviewService.rejectProfile(10L, "admin@talentlink.demo", "   "));

        assertTrue(ex.getMessage().contains("Bắt buộc nhập lý do từ chối"));
        verify(profileRepository, never()).save(any());
        verify(reviewLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AAF-4: Duyệt hồ sơ không ở trạng thái PENDING (Trường hợp lỗi chuyển sai thứ tự) bị chặn")
    void approveProfile_NotPending_ThrowsBusinessException() {
        Profile draftProfile = new Profile();
        draftProfile.setId(10L);
        draftProfile.setApprovalStatus("DRAFT");

        when(profileRepository.findById(10L)).thenReturn(Optional.of(draftProfile));
        doThrow(new BusinessException("Chuyển sai thứ tự", "/admin/reviews"))
                .when(profileWorkflowService)
                .validateTransition(ProfileApprovalStatus.DRAFT, ProfileApprovalStatus.APPROVED);

        assertThrows(BusinessException.class,
                () -> adminReviewService.approveProfile(10L, "admin@talentlink.demo", "OK"));

        verify(reviewLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AAF-5: Hàng chờ duyệt phân trang chỉ truy vấn các hồ sơ ở trạng thái PENDING")
    void getPendingQueue_QueriesPendingProfilesWithPagination() {
        Profile p1 = new Profile();
        p1.setId(1L);
        p1.setApprovalStatus("PENDING");
        Page<Profile> page = new PageImpl<>(List.of(p1));

        when(profileRepository.findByApprovalStatusOrderBySubmittedAtAscIdAsc(eq("PENDING"), any(Pageable.class)))
                .thenReturn(page);

        Page<Profile> result = adminReviewService.getPendingQueue(0, 8);

        assertEquals(1, result.getContent().size());
        assertEquals(1L, result.getContent().get(0).getId());
    }
}
