package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.entity.Notification;
import com.talentlink.talentlink.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller Thông báo trong hệ thống tại /notifications (Task T4E7AB6):
 * - Xem danh sách thông báo phân trang (Tất cả / Chưa đọc).
 * - Bấm vào thông báo (/notifications/{id}/open): tự động đánh dấu đã đọc và chuyển tới đúng trang liên quan.
 * - Nút "Đọc tất cả" (POST /notifications/read-all): đánh dấu tất cả thông báo chưa đọc thành đã đọc.
 */
@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String listMyNotifications(
            @RequestParam(value = "filter", defaultValue = "all") String filter,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            Authentication authentication,
            Model model) {

        String email = authentication.getName();
        boolean unreadOnly = "unread".equalsIgnoreCase(filter);

        Page<Notification> notificationPage = notificationService.listNotifications(email, unreadOnly, page, size);
        long unreadCount = notificationService.countUnreadByEmail(email);
        long totalCount = notificationService.countAllByEmail(email);

        model.addAttribute("notificationPage", notificationPage);
        model.addAttribute("filter", unreadOnly ? "unread" : "all");
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("currentUserEmail", email);
        model.addAttribute("dashboardUrl", resolveDashboardUrl(authentication));
        return "notifications/list";
    }

    @GetMapping("/{id}/open")
    public String openNotificationGet(@PathVariable("id") Long id, Authentication authentication) {
        String targetUrl = notificationService.openAndMarkAsRead(authentication.getName(), id);
        return "redirect:" + targetUrl;
    }

    @PostMapping("/{id}/open")
    public String openNotificationPost(@PathVariable("id") Long id, Authentication authentication) {
        String targetUrl = notificationService.openAndMarkAsRead(authentication.getName(), id);
        return "redirect:" + targetUrl;
    }

    @PostMapping("/read-all")
    public String markAllNotificationsRead(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        int updated = notificationService.markAllAsRead(authentication.getName());
        if (updated > 0) {
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã đánh dấu đọc tất cả " + updated + " thông báo chưa đọc!");
        } else {
            FlashMessageHelper.addInfo(redirectAttributes,
                    "Tất cả thông báo của bạn đều đã được đọc.");
        }
        return "redirect:/notifications";
    }

    private String resolveDashboardUrl(Authentication authentication) {
        if (authentication == null) {
            return "/";
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_ADMIN".equals(role)) {
                return "/admin/dashboard";
            }
            if ("ROLE_PARTNER".equals(role)) {
                return "/partner/dashboard";
            }
            if ("ROLE_STUDENT".equals(role)) {
                return "/me/dashboard";
            }
        }
        return "/";
    }
}
