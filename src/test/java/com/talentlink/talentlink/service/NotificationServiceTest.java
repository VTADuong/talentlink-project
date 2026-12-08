package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.repository.NotificationRepository;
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

/**
 * Unit test cho NotificationService (Task T4E7AB6 — Thông báo trong hệ thống).
 */
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    private NotificationService notificationService;
    private User student;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, userRepository);

        student = new User();
        student.setId(10L);
        student.setEmail("student01@talentlink.demo");
        student.setFullName("Sinh Viên 01");
        student.setRole("STUDENT");
    }

    @Test
    @DisplayName("T4E7AB6-1: Tạo thông báo mới mặc định chưa đọc (read = false) kèm đường dẫn trang liên quan")
    void createNotification_ValidInput_SavesUnreadNotification() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Notification saved = notificationService.createNotification(
                10L,
                NotificationType.PROFILE_APPROVED,
                "Hồ sơ của bạn đã được duyệt Công khai",
                "Quản trị viên đã phê duyệt hồ sơ của bạn.",
                "/me/profile");

        assertNotNull(saved);
        assertEquals(10L, saved.getUserId());
        assertEquals("PROFILE_APPROVED", saved.getType());
        assertEquals("/me/profile", saved.getTargetUrl());
        assertFalse(saved.isRead());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    @DisplayName("T4E7AB6-2: Gửi thông báo tới tất cả Quản trị viên đang hoạt động khi có yêu cầu phỏng vấn mới")
    void notifyAllAdmins_SendsToEachActiveAdmin() {
        User admin1 = new User();
        admin1.setId(1L);
        User admin2 = new User();
        admin2.setId(2L);

        when(userRepository.findByRoleIgnoreCaseAndLockedFalse("ADMIN")).thenReturn(List.of(admin1, admin2));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyAllAdmins(
                NotificationType.INTERVIEW_NEW,
                "Yêu cầu phỏng vấn mới",
                "Đối tác vừa gửi yêu cầu phỏng vấn.",
                "/admin/interviews?status=PENDING");

        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    @DisplayName("T4E7AB6-3: Bấm mở thông báo của chính mình tự động đánh dấu đã đọc và trả về đúng targetUrl")
    void openAndMarkAsRead_OwnerNotification_MarksReadAndReturnsTargetUrl() {
        Notification notif = new Notification();
        notif.setId(55L);
        notif.setUserId(10L);
        notif.setTargetUrl("/me/interviews?status=FORWARDED");
        notif.setRead(false);

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(notificationRepository.findById(55L)).thenReturn(Optional.of(notif));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        String targetUrl = notificationService.openAndMarkAsRead("student01@talentlink.demo", 55L);

        assertEquals("/me/interviews?status=FORWARDED", targetUrl);
        assertTrue(notif.isRead());
        assertNotNull(notif.getReadAt());
        verify(notificationRepository).save(notif);
    }

    @Test
    @DisplayName("T4E7AB6-4: Chặn mở thông báo của người dùng khác (403 ForbiddenOperationException)")
    void openAndMarkAsRead_OtherUsersNotification_ThrowsForbidden() {
        Notification otherNotif = new Notification();
        otherNotif.setId(88L);
        otherNotif.setUserId(999L);
        otherNotif.setTargetUrl("/partner/interviews");

        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(notificationRepository.findById(88L)).thenReturn(Optional.of(otherNotif));

        assertThrows(ForbiddenOperationException.class,
                () -> notificationService.openAndMarkAsRead("student01@talentlink.demo", 88L));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB6-5: Đánh dấu đọc tất cả thông báo chưa đọc và đếm chính xác số chưa đọc trên Header")
    void markAllAsRead_AndCountUnread_WorksAccurately() {
        when(userRepository.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(notificationRepository.countByUserIdAndReadFalse(10L)).thenReturn(4L);
        when(notificationRepository.markAllAsReadByUserId(eq(10L), any(LocalDateTime.class))).thenReturn(4);

        assertEquals(4L, notificationService.countUnreadByEmail("student01@talentlink.demo"));
        assertEquals(4, notificationService.markAllAsRead("student01@talentlink.demo"));
        assertEquals(0L, notificationService.countUnreadByEmail(""));
    }
}
