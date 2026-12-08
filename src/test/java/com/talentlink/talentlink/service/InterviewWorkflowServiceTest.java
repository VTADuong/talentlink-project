package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit test cho InterviewWorkflowService (Task T4E7AB5 — Xử lý yêu cầu phỏng vấn):
 * Đã gửi (PENDING) -> Admin chuyển (FORWARDED) -> Sinh viên Chấp nhận (chốt lịch hẹn) / Từ chối (bắt buộc lý do),
 * Admin hủy khi cần, và cô lập quyền giữa các bên.
 */
@ExtendWith(MockitoExtension.class)
class InterviewWorkflowServiceTest {

    @Mock
    private InterviewRequestRepository interviewRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private AvatarService avatarService;

    private InterviewWorkflowService workflowService;
    private User admin;
    private User student;
    private Profile studentProfile;

    @BeforeEach
    void setUp() {
        workflowService = new InterviewWorkflowService(
                interviewRequestRepository, userRepository, profileRepository, avatarService);

        admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@talentlink.demo");
        admin.setFullName("Quản Trị Viên");
        admin.setRole("ADMIN");

        student = new User();
        student.setId(10L);
        student.setEmail("student01@talentlink.demo");
        student.setFullName("Sinh Viên 01");
        student.setRole("STUDENT");

        studentProfile = new Profile();
        studentProfile.setId(101L);
        studentProfile.setUserId(10L);
    }

    @Test
    @DisplayName("T4E7AB5-1: Admin chuyển yêu cầu từ Đã gửi (PENDING) -> Đã chuyển cho sinh viên (FORWARDED)")
    void forwardToStudent_PendingRequest_TransitionsToForwarded() {
        InterviewRequest req = new InterviewRequest();
        req.setId(5L);
        req.setStatus("PENDING");

        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(interviewRequestRepository.findById(5L)).thenReturn(Optional.of(req));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest forwarded = workflowService.forwardToStudent(
                "admin@talentlink.demo", 5L, "Hồ sơ phù hợp, chuyển sinh viên xác nhận lịch.");

        assertEquals("FORWARDED", forwarded.getStatus());
        assertEquals(1L, forwarded.getForwardedByAdminId());
        assertEquals("Quản Trị Viên", forwarded.getForwardedByAdminName());
        assertNotNull(forwarded.getForwardedAt());
        assertEquals("Hồ sơ phù hợp, chuyển sinh viên xác nhận lịch.", forwarded.getAdminNote());
    }

    @Test
    @DisplayName("T4E7AB5-2: Chặn Admin chuyển yêu cầu không ở trạng thái PENDING")
    void forwardToStudent_AlreadyForwarded_ThrowsBusinessException() {
        InterviewRequest req = new InterviewRequest();
        req.setId(5L);
        req.setStatus("FORWARDED");

        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(interviewRequestRepository.findById(5L)).thenReturn(Optional.of(req));

        assertThrows(BusinessException.class,
                () -> workflowService.forwardToStudent("admin@talentlink.demo", 5L, null));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB5-3: Sinh viên chấp nhận yêu cầu (FORWARDED -> ACCEPTED) và tự động CHỐT LỊCH HẸN")
    void acceptByStudent_ForwardedRequest_AcceptsAndConfirmsSchedule() {
        LocalDateTime proposed = LocalDateTime.of(2026, 12, 22, 9, 30);
        InterviewRequest req = new InterviewRequest();
        req.setId(6L);
        req.setProfileId(101L);
        req.setStatus("FORWARDED");
        req.setProposedTime(proposed);

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(studentProfile));
        when(interviewRequestRepository.findById(6L)).thenReturn(Optional.of(req));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest accepted = workflowService.acceptByStudent(
                "student01@talentlink.demo", 6L, "Em xác nhận tham gia đúng giờ!");

        assertEquals("ACCEPTED", accepted.getStatus());
        assertEquals(proposed, accepted.getScheduledAt());
        assertEquals("Em xác nhận tham gia đúng giờ!", accepted.getStudentResponseNote());
        assertNotNull(accepted.getRespondedAt());
    }

    @Test
    @DisplayName("T4E7AB5-4: Sinh viên từ chối yêu cầu (FORWARDED -> DECLINED) kèm lý do rõ ràng")
    void declineByStudent_WithReason_TransitionsToDeclined() {
        InterviewRequest req = new InterviewRequest();
        req.setId(7L);
        req.setProfileId(101L);
        req.setStatus("FORWARDED");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(studentProfile));
        when(interviewRequestRepository.findById(7L)).thenReturn(Optional.of(req));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest declined = workflowService.declineByStudent(
                "student01@talentlink.demo", 7L, "Em bị trùng lịch thi cuối kỳ vào khung giờ này");

        assertEquals("DECLINED", declined.getStatus());
        assertNull(declined.getScheduledAt());
        assertEquals("Em bị trùng lịch thi cuối kỳ vào khung giờ này", declined.getStudentResponseNote());
        assertNotNull(declined.getRespondedAt());
    }

    @Test
    @DisplayName("T4E7AB5-5: Chặn Sinh viên từ chối khi bỏ trống lý do (Bắt buộc có lý do)")
    void declineByStudent_BlankReason_ThrowsBusinessException() {
        InterviewRequest req = new InterviewRequest();
        req.setId(7L);
        req.setProfileId(101L);
        req.setStatus("FORWARDED");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(studentProfile));
        when(interviewRequestRepository.findById(7L)).thenReturn(Optional.of(req));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workflowService.declineByStudent("student01@talentlink.demo", 7L, "   "));
        assertTrue(ex.getMessage().contains("lý do"));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB5-6: Cô lập quyền — Sinh viên không được phản hồi yêu cầu phỏng vấn của sinh viên khác (403)")
    void acceptByStudent_OtherStudentsRequest_ThrowsForbidden() {
        InterviewRequest otherReq = new InterviewRequest();
        otherReq.setId(8L);
        otherReq.setProfileId(999L);
        otherReq.setStatus("FORWARDED");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(studentProfile));
        when(interviewRequestRepository.findById(8L)).thenReturn(Optional.of(otherReq));

        assertThrows(ForbiddenOperationException.class,
                () -> workflowService.acceptByStudent("student01@talentlink.demo", 8L, null));
        verify(interviewRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB5-7: Chặn Sinh viên phản hồi yêu cầu chưa được Admin chuyển (PENDING)")
    void acceptByStudent_UnforwardedPendingRequest_ThrowsBusinessException() {
        InterviewRequest pendingReq = new InterviewRequest();
        pendingReq.setId(9L);
        pendingReq.setProfileId(101L);
        pendingReq.setStatus("PENDING");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.of(studentProfile));
        when(interviewRequestRepository.findById(9L)).thenReturn(Optional.of(pendingReq));

        assertThrows(BusinessException.class,
                () -> workflowService.acceptByStudent("student01@talentlink.demo", 9L, null));
    }

    @Test
    @DisplayName("T4E7AB5-8: Admin hủy yêu cầu khi cần (FORWARDED -> CANCELLED); chặn hủy yêu cầu đã DECLINED")
    void cancelByAdmin_ActiveCancelsAndDeclinedBlocked() {
        InterviewRequest forwardedReq = new InterviewRequest();
        forwardedReq.setId(10L);
        forwardedReq.setStatus("FORWARDED");

        InterviewRequest declinedReq = new InterviewRequest();
        declinedReq.setId(11L);
        declinedReq.setStatus("DECLINED");

        when(userRepository.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(interviewRequestRepository.findById(10L)).thenReturn(Optional.of(forwardedReq));
        when(interviewRequestRepository.findById(11L)).thenReturn(Optional.of(declinedReq));
        when(interviewRequestRepository.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewRequest cancelled = workflowService.cancelByAdmin(
                "admin@talentlink.demo", 10L, "Đối tác đã đóng vị trí tuyển dụng");
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals("ADMIN", cancelled.getCancelledByRole());
        assertEquals("Đối tác đã đóng vị trí tuyển dụng", cancelled.getAdminNote());

        assertThrows(BusinessException.class,
                () -> workflowService.cancelByAdmin("admin@talentlink.demo", 11L, "Hủy"));
    }
}
