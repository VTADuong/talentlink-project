package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import com.talentlink.talentlink.service.PartnerShortlistService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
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
 * Controller Trang tìm ứng viên công khai cho Đối tác tại /partner/candidates (Task T4E7AB1 & T4E7AB3):
 * - Toàn bộ điều kiện lọc, sắp xếp và phân trang nằm trên query params URL (GET)
 *   để chia sẻ link trực tiếp và quay lại từ trang chi tiết không bị mất bộ lọc.
 * - Tích hợp thêm/bỏ Shortlist kèm ghi chú riêng ngay trên trang tìm kiếm và trang chi tiết.
 */
@Controller
@RequestMapping("/partner/candidates")
public class PartnerCandidateController {

    private final PartnerCandidateSearchService candidateSearchService;
    private final PartnerShortlistService partnerShortlistService;

    public PartnerCandidateController(
            PartnerCandidateSearchService candidateSearchService,
            PartnerShortlistService partnerShortlistService) {
        this.candidateSearchService = candidateSearchService;
        this.partnerShortlistService = partnerShortlistService;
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

        String partnerEmail = authentication != null ? authentication.getName() : "partner1@talentlink.demo";
        List<Long> pageProfileIds = candidatePage.getContent().stream()
                .map(CandidateCardDto::getProfileId)
                .toList();
        Map<Long, ShortlistItem> shortlistedMap = partnerShortlistService
                .getShortlistMapForProfiles(partnerEmail, pageProfileIds);
        long shortlistTotalCount = partnerShortlistService.countMyShortlist(partnerEmail);

        model.addAttribute("candidatePage", candidatePage);
        model.addAttribute("availableSkills", candidateSearchService.listFilterableSkills());
        model.addAttribute("currentListUrl", currentListUrl);
        model.addAttribute("shortlistedMap", shortlistedMap);
        model.addAttribute("shortlistTotalCount", shortlistTotalCount);
        model.addAttribute("currentPartnerEmail", partnerEmail);
        return "partner/candidates";
    }

    @GetMapping("/{id}")
    public String viewPublicCandidateDetail(
            @PathVariable("id") Long profileId,
            @RequestParam(value = "backUrl", required = false) String backUrl,
            HttpServletRequest request,
            Authentication authentication,
            Model model) {

        ProfilePreviewDto preview = candidateSearchService.getPublicCandidateDetail(profileId);
        String safeBackUrl = (backUrl != null && (backUrl.startsWith("/partner/candidates") || backUrl.startsWith("/partner/shortlist")))
                ? backUrl
                : "/partner/candidates";

        String partnerEmail = authentication != null ? authentication.getName() : "partner1@talentlink.demo";
        String currentQuery = request.getQueryString();
        String currentDetailUrl = (currentQuery != null && !currentQuery.isBlank())
                ? "/partner/candidates/" + profileId + "?" + currentQuery
                : "/partner/candidates/" + profileId;

        ShortlistItem shortlistItem = partnerShortlistService
                .findShortlistItem(partnerEmail, profileId)
                .orElse(null);
        long shortlistTotalCount = partnerShortlistService.countMyShortlist(partnerEmail);

        model.addAttribute("preview", preview);
        model.addAttribute("backUrl", safeBackUrl);
        model.addAttribute("currentDetailUrl", currentDetailUrl);
        model.addAttribute("shortlistItem", shortlistItem);
        model.addAttribute("shortlistTotalCount", shortlistTotalCount);
        model.addAttribute("currentPartnerEmail", partnerEmail);
        return "partner/candidate-detail";
    }
}
