package com.talentlink.talentlink.service;

import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.NotificationRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ Thông báo trong hệ thống TalentLink (Task T4E7AB6):
 * - Tạo thông báo tự động khi: hồ sơ được duyệt/từ chối, có yêu cầu phỏng vấn mới, yêu cầu được chuyển/trả lời/hủy.
 * - Đếm số thông báo chưa đọc hiển thị trên chuông ở Header.
 * - Xem danh sách thông báo phân trang, bấm vào mở đúng trang liên quan + đánh dấu đã đọc, và nút Đọc tất cả.
 */
@Service
public class NotificationService {

    public static final int DEFAULT_PAGE_SIZE = 10;

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    /**
     * Tạo một thông báo mới cho 1 người dùng cụ thể.
     */
    @Transactional
    public Notification createNotification(
            Long userId,
            NotificationType type,
            String title,
            String message,
            String targetUrl) {
        if (userId == null || type == null || title == null || title.isBlank()) {
            return null;
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type.name());
        notification.setTitle(truncate(title.trim(), 200));
        notification.setMessage(truncate(message != null ? message.trim() : "", 1000));
        notification.setTargetUrl(sanitizeTargetUrl(targetUrl));
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        return notificationRepository.save(notification);
    }

    /**
     * Gửi thông báo cho toàn bộ Quản trị viên (ADMIN) đang hoạt động.
     */
    @Transactional
    public void notifyAllAdmins(
            NotificationType type,
            String title,
            String message,
            String targetUrl) {
        List<User> admins = userRepository.findByRoleIgnoreCaseAndLockedFalse("ADMIN");
        if (admins == null || admins.isEmpty()) {
            return;
        }
        for (User admin : admins) {
            createNotification(admin.getId(), type, title, message, targetUrl);
        }
    }

    /**
     * Đếm số thông báo chưa đọc của người dùng hiện tại (hiển thị badge đỏ trên chuông Header).
     */
    @Transactional(readOnly = true)
    public long countUnreadByEmail(String email) {
        if (email == null || email.isBlank()) {
            return 0L;
        }
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(user -> notificationRepository.countByUserIdAndReadFalse(user.getId()))
                .orElse(0L);
    }

    @Transactional(readOnly = true)
    public long countAllByEmail(String email) {
        if (email == null || email.isBlank()) {
            return 0L;
        }
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(user -> notificationRepository.countByUserId(user.getId()))
                .orElse(0L);
    }

    /**
     * Lấy danh sách thông báo phân trang (tất cả hoặc chỉ chưa đọc).
     */
    @Transactional(readOnly = true)
    public Page<Notification> listNotifications(String email, boolean unreadOnly, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0 || size > 30) ? DEFAULT_PAGE_SIZE : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Optional<User> userOpt = (email == null || email.isBlank())
                ? Optional.empty()
                : userRepository.findByEmailIgnoreCase(email.trim());
        if (userOpt.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        Long userId = userOpt.get().getId();
        return unreadOnly
                ? notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
    }

    /**
     * Mở một thông báo: kiểm tra chính chủ, tự động đánh dấu ĐÃ ĐỌC và trả về targetUrl để chuyển trang.
     */
    @Transactional
    public String openAndMarkAsRead(String email, Long notificationId) {
        User currentUser = requireUser(email);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Thông báo", notificationId));

        if (!currentUser.getId().equals(notification.getUserId())) {
            throw new ForbiddenOperationException("Bạn không có quyền xem thông báo của người dùng khác!");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }

        return sanitizeTargetUrl(notification.getTargetUrl());
    }

    /**
     * Đánh dấu TẤT CẢ thông báo chưa đọc của người dùng hiện tại là đã đọc.
     */
    @Transactional
    public int markAllAsRead(String email) {
        User currentUser = requireUser(email);
        return notificationRepository.markAllAsReadByUserId(currentUser.getId(), LocalDateTime.now());
    }

    private User requireUser(String email) {
        if (email == null || email.isBlank()) {
            throw new ResourceNotFoundException("Tài khoản người dùng", "trống");
        }
        return userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Tài khoản người dùng", email));
    }

    private String sanitizeTargetUrl(String targetUrl) {
        if (targetUrl != null && targetUrl.startsWith("/") && !targetUrl.startsWith("//")) {
            return targetUrl;
        }
        return "/notifications";
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
