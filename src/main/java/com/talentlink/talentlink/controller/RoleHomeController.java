package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.AdminDashboardStatsDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.service.AdminDashboardService;
import com.talentlink.talentlink.service.AvatarService;
import com.talentlink.talentlink.service.CustomUserPrincipal;
import com.talentlink.talentlink.service.ProfileViewService;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller trang chủ riêng cho từng vai trò sau khi đăng nhập:
 * - /admin, /admin/dashboard : Dashboard thống kê Quản trị viên (Chart.js — Task T4E7AB7)
 * - /partner/**              : Chỉ dành cho PARTNER
 * - /me/**                   : Chỉ dành cho STUDENT
 */
@Controller
public class RoleHomeController {

    private final ProfileRepository profileRepository;
    private final AvatarService avatarService;
    private final ObjectProvider<AdminDashboardService> adminDashboardServiceProvider;
    private final ProfileViewService profileViewService;

    public RoleHomeController(
            ProfileRepository profileRepository,
            AvatarService avatarService,
            ObjectProvider<AdminDashboardService> adminDashboardServiceProvider) {
        this.profileRepository = profileRepository;
        this.avatarService = avatarService;
        this.adminDashboardServiceProvider = adminDashboardServiceProvider;
        this.profileViewService = profileViewService;
    }

    @GetMapping({ "/admin", "/admin/dashboard" })
    public String adminHome(Authentication authentication, Model model) {
        model.addAttribute("currentUsername",
                authentication != null ? authentication.getName() : "admin@talentlink.demo");
        model.addAttribute("roleLabel", "ADMIN (Quản trị viên)");

        AdminDashboardService dashboardService = adminDashboardServiceProvider.getIfAvailable();
        AdminDashboardStatsDto stats = (dashboardService != null)
                ? dashboardService.getDashboardStats()
                : AdminDashboardStatsDto.empty();
        model.addAttribute("dashboardStats", stats != null ? stats : AdminDashboardStatsDto.empty());
        return "dashboard/admin-home";
    }

    @GetMapping({ "/partner", "/partner/dashboard" })
    public String partnerHome(Authentication authentication, Model model) {
        model.addAttribute("currentUsername",
                authentication != null ? authentication.getName() : "partner1@talentlink.demo");
        model.addAttribute("roleLabel", "PARTNER (Đối tác / Nhà tuyển dụng)");
        return "dashboard/partner-home";
    }

    @GetMapping({ "/me", "/me/dashboard" })
    public String studentHome(Authentication authentication, Model model) {
        String currentUsername = authentication != null ? authentication.getName() : "student01@talentlink.demo";
        model.addAttribute("currentUsername", currentUsername);
        model.addAttribute("roleLabel", "STUDENT (Sinh viên / Ứng viên)");

        String displayName = currentUsername;
        long profileViewCount = 0L;
        long uniquePartnerViewCount = 0L;
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserPrincipal principal) {
            displayName = principal.getFullName();
            model.addAttribute("fullName", displayName);
            Optional<Profile> profileOpt = profileRepository.findByUserId(principal.getId());
            if (profileOpt.isPresent()) {
                Profile profile = profileOpt.get();
                model.addAttribute("studentProfile", profile);
                profileViewCount = profileViewService.countTotalViews(profile.getId());
                uniquePartnerViewCount = profileViewService.countUniquePartners(profile.getId());
            }
        }

        model.addAttribute("profileViewCount", profileViewCount);
        model.addAttribute("uniquePartnerViewCount", uniquePartnerViewCount);
        model.addAttribute("avatarInitial", avatarService.extractInitialFromName(displayName));
        return "dashboard/student-home";
    }
}
