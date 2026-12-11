package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.service.PartnerShortlistService;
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
 * Controller quản lý Shortlist ứng viên của Đối tác (/partner/shortlist — Task T4E7AB3):
 * - Xem trang Shortlist của tôi có phân trang.
 * - Thêm ứng viên vào Shortlist kèm ghi chú riêng (chặn thêm trùng).
 * - Cập nhật ghi chú riêng và bỏ ứng viên khỏi Shortlist từ trang tìm kiếm, trang chi tiết hoặc trang Shortlist.
 */
@Controller
@RequestMapping("/partner/shortlist")
public class PartnerShortlistController {

    private final PartnerShortlistService partnerShortlistService;

    public PartnerShortlistController(PartnerShortlistService partnerShortlistService) {
        this.partnerShortlistService = partnerShortlistService;
    }

    @GetMapping
    public String viewMyShortlist(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "6") int size,
            Authentication authentication,
            Model model) {

        String partnerEmail = authentication.getName();
        Page<ShortlistCardDto> shortlistPage = partnerShortlistService.getMyShortlistPage(partnerEmail, page, size);
        String currentShortlistUrl = "/partner/shortlist?page=" + shortlistPage.getNumber() + "&size=" + shortlistPage.getSize();

        model.addAttribute("shortlistPage", shortlistPage);
        model.addAttribute("shortlistTotalCount", shortlistPage.getTotalElements());
        model.addAttribute("currentShortlistUrl", currentShortlistUrl);
        model.addAttribute("currentPartnerEmail", partnerEmail);
        return "partner/shortlist";
    }

    @PostMapping("/add")
    public String addCandidateToShortlist(
            @RequestParam("profileId") Long profileId,
            @RequestParam(value = "privateNote", required = false) String privateNote,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String partnerEmail = authentication.getName();
        try {
            partnerShortlistService.addToShortlist(partnerEmail, profileId, privateNote);
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã thêm ứng viên vào Shortlist của bạn kèm ghi chú riêng thành công!");
        } catch (BusinessException ex) {
            FlashMessageHelper.addWarning(redirectAttributes, ex.getMessage());
        }
        return "redirect:" + resolveSafeRedirectUrl(redirectUrl, "/partner/shortlist");
    }

    @PostMapping("/{profileId}/note")
    public String updateShortlistNote(
            @PathVariable("profileId") Long profileId,
            @RequestParam(value = "privateNote", required = false) String privateNote,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String partnerEmail = authentication.getName();
        try {
            partnerShortlistService.updatePrivateNote(partnerEmail, profileId, privateNote);
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã cập nhật ghi chú riêng cho ứng viên trong Shortlist thành công!");
        } catch (BusinessException ex) {
            FlashMessageHelper.addError(redirectAttributes, ex.getMessage());
        }
        return "redirect:" + resolveSafeRedirectUrl(redirectUrl, "/partner/shortlist");
    }

    @PostMapping("/{profileId}/remove")
    public String removeCandidateFromShortlist(
            @PathVariable("profileId") Long profileId,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String partnerEmail = authentication.getName();
        partnerShortlistService.removeFromShortlist(partnerEmail, profileId);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Đã bỏ ứng viên khỏi danh sách Shortlist của bạn!");
        return "redirect:" + resolveSafeRedirectUrl(redirectUrl, "/partner/shortlist");
    }

    private String resolveSafeRedirectUrl(String redirectUrl, String fallback) {
        if (redirectUrl != null && redirectUrl.startsWith("/partner/") && !redirectUrl.startsWith("//")) {
            return redirectUrl;
        }
        return fallback;
    }
}
