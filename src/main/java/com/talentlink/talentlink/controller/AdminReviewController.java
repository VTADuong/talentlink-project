package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.service.AdminReviewService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller Quản trị duyệt hồ sơ tại /admin/reviews (Task T4E7AAF):
 * - Hàng chờ duyệt phân trang.
 * - Xem chi tiết hồ sơ ứng viên.
 * - Duyệt hoặc Từ chối (bắt buộc ghi lý do).
 * - Lưu & hiển thị lịch sử duyệt (ai, lúc nào, kết quả, lý do).
 */
@Controller
@RequestMapping("/admin/reviews")
public class AdminReviewController {

    private final AdminReviewService adminReviewService;

    public AdminReviewController(AdminReviewService adminReviewService) {
        this.adminReviewService = adminReviewService;
    }

    @GetMapping
    public String reviewQueue(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "8") int size,
            Authentication authentication,
            Model model) {

        Page<Profile> pendingPage = adminReviewService.getPendingQueue(page, size);
        Map<Long, User> ownerMap = adminReviewService.getUserMapForProfiles(pendingPage.getContent());
        List<ProfileReviewLog> recentLogs = adminReviewService.listRecentReviewLogs();

        model.addAttribute("pendingPage", pendingPage);
        model.addAttribute("ownerMap", ownerMap);
        model.addAttribute("pendingCount", adminReviewService.countPendingProfiles());
        model.addAttribute("recentLogs", recentLogs);
        model.addAttribute("currentAdminEmail", authentication != null ? authentication.getName() : "admin@talentlink.demo");
        return "admin/reviews";
    }

    @GetMapping("/{id}")
    public String reviewDetail(
            @PathVariable("id") Long profileId,
            Authentication authentication,
            Model model) {

        Profile profile = adminReviewService.getProfileById(profileId);
        Optional<User> ownerOpt = adminReviewService.getProfileOwner(profile);
        ProfilePreviewDto preview = adminReviewService.getFullProfilePreview(profileId);
        List<ProfileReviewLog> reviewHistory = adminReviewService.listReviewHistory(profileId);

        model.addAttribute("profile", profile);
        model.addAttribute("profileOwner", ownerOpt.orElse(null));
        model.addAttribute("preview", preview);
        model.addAttribute("reviewHistory", reviewHistory);
        model.addAttribute("currentAdminEmail", authentication != null ? authentication.getName() : "admin@talentlink.demo");
        return "admin/review-detail";
    }

    @PostMapping("/{id}/approve")
    public String approveProfile(
            @PathVariable("id") Long profileId,
            @RequestParam(value = "note", required = false) String note,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String adminEmail = authentication != null ? authentication.getName() : "";
        adminReviewService.approveProfile(profileId, adminEmail, note);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Đã DUYỆT hồ sơ #" + profileId + " sang trạng thái Công khai và lưu vào lịch sử duyệt!");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/reject")
    public String rejectProfile(
            @PathVariable("id") Long profileId,
            @RequestParam(value = "reason", required = false) String reason,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            Model model) {

        String cleanReason = reason != null ? reason.trim() : "";
        if (cleanReason.length() < AdminReviewService.MIN_REJECTION_REASON_LENGTH) {
            Profile profile = adminReviewService.getProfileById(profileId);
            model.addAttribute("profile", profile);
            model.addAttribute("profileOwner", adminReviewService.getProfileOwner(profile).orElse(null));
            model.addAttribute("preview", adminReviewService.getFullProfilePreview(profileId));
            model.addAttribute("reviewHistory", adminReviewService.listReviewHistory(profileId));
            model.addAttribute("rejectReasonInput", reason);
            model.addAttribute("rejectError",
                    "Bắt buộc nhập lý do từ chối (tối thiểu " + AdminReviewService.MIN_REJECTION_REASON_LENGTH + " ký tự) để sinh viên biết cần chỉnh sửa nội dung nào!");
            model.addAttribute("currentAdminEmail", authentication != null ? authentication.getName() : "admin@talentlink.demo");
            return "admin/review-detail";
        }

        String adminEmail = authentication != null ? authentication.getName() : "";
        adminReviewService.rejectProfile(profileId, adminEmail, cleanReason);
        FlashMessageHelper.addWarning(redirectAttributes,
                "Đã TỪ CHỐI hồ sơ #" + profileId + " và gửi lý do từ chối về trang hồ sơ của sinh viên!");
        return "redirect:/admin/reviews";
    }
}
