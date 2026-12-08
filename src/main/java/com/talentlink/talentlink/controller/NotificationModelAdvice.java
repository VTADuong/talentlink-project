package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.service.NotificationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * ControllerAdvice toàn cục (Task T4E7AB6):
 * Tự động cung cấp biến `unreadNotificationCount` cho mọi trang của người dùng đã đăng nhập
 * để hiển thị chuông thông báo kèm số chưa đọc trên Header.
 */
@ControllerAdvice
public class NotificationModelAdvice {

    private final ObjectProvider<NotificationService> notificationServiceProvider;

    public NotificationModelAdvice(ObjectProvider<NotificationService> notificationServiceProvider) {
        this.notificationServiceProvider = notificationServiceProvider;
    }

    @ModelAttribute("unreadNotificationCount")
    public long populateUnreadNotificationCount(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return 0L;
        }
        NotificationService service = notificationServiceProvider.getIfAvailable();
        if (service == null) {
            return 0L;
        }
        return service.countUnreadByEmail(authentication.getName());
    }
}
