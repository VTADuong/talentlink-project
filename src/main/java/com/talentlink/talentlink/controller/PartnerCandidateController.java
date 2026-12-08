package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller Trang tìm ứng viên công khai cho Đối tác tại /partner/candidates (Task T4E7AB1):
 * - Toàn bộ điều kiện lọc, sắp xếp và phân trang nằm trên query params URL (GET)
 *   để chia sẻ link trực tiếp và quay lại từ trang chi tiết không bị mất bộ lọc.
 */
@Controller
@RequestMapping("/partner/candidates")
public class PartnerCandidateController {

    private final PartnerCandidateSearchService candidateSearchService;

    public PartnerCandidateController(PartnerCandidateSearchService candidateSearchService) {
        this.candidateSearchService = candidateSearchService;
    }

    @GetMapping
    public String searchCandidates(
            @ModelAttribute("filter") CandidateSearchFilterDto filter,
            HttpServletRequest request,
            Authentication authentication,
            Model model) {

        Page<CandidateCardDto> candidatePage = candidateSearchService.searchPublicCandidates(filter);
        String currentQuery = request.getQueryString();
        String currentListUrl = (currentQuery != null && !currentQuery.isBlank())
                ? "/partner/candidates?" + currentQuery
                : "/partner/candidates";

        model.addAttribute("candidatePage", candidatePage);
        model.addAttribute("availableSkills", candidateSearchService.listFilterableSkills());
        model.addAttribute("currentListUrl", currentListUrl);
        model.addAttribute("currentPartnerEmail", authentication != null ? authentication.getName() : "partner1@talentlink.demo");
        return "partner/candidates";
    }

    @GetMapping("/{id}")
    public String viewPublicCandidateDetail(
            @PathVariable("id") Long profileId,
            @RequestParam(value = "backUrl", required = false) String backUrl,
            Authentication authentication,
            Model model) {

        ProfilePreviewDto preview = candidateSearchService.getPublicCandidateDetail(profileId);
        String safeBackUrl = (backUrl != null && backUrl.startsWith("/partner/candidates"))
                ? backUrl
                : "/partner/candidates";

        model.addAttribute("preview", preview);
        model.addAttribute("backUrl", safeBackUrl);
        model.addAttribute("currentPartnerEmail", authentication != null ? authentication.getName() : "partner1@talentlink.demo");
        return "partner/candidate-detail";
    }
}
