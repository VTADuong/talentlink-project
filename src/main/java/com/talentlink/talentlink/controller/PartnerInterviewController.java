package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.InterviewRequestFormDto;
import com.talentlink.talentlink.dto.PartnerInterviewViewDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import com.talentlink.talentlink.service.PartnerInterviewService;
import com.talentlink.talentlink.service.PartnerShortlistService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller quản lý Yêu cầu phỏng vấn của Đối tác (/partner/interviews & POST /partner/candidates/{id}/interview-request — Task T4E7AB4):
 * - Gửi yêu cầu phỏng vấn với vị trí, hình thức (Online/Offline), thời gian đề xuất (sau hiện tại), ghi chú.
 * - Chặn gửi mới khi đã có yêu cầu đang xử lý cho cùng ứng viên.
 * - Xem danh sách yêu cầu phỏng vấn của Đối tác kèm bộ lọc trạng thái và phân trang.
 */
@Controller
@RequestMapping("/partner")
public class PartnerInterviewController {

    private final PartnerInterviewService partnerInterviewService;
    private final PartnerCandidateSearchService candidateSearchService;
    private final PartnerShortlistService partnerShortlistService;

    public PartnerInterviewController(
            PartnerInterviewService partnerInterviewService,
            PartnerCandidateSearchService candidateSearchService,
            PartnerShortlistService partnerShortlistService) {
        this.partnerInterviewService = partnerInterviewService;
        this.candidateSearchService = candidateSearchService;
        this.partnerShortlistService = partnerShortlistService;
    }

    @GetMapping("/interviews")
    public String listMyInterviews(
            @RequestParam(value = "status", defaultValue = "ALL") String statusFilter,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "8") int size,
            Authentication authentication,
            Model model) {

        String partnerEmail = authentication.getName();
        Page<PartnerInterviewViewDto> interviewPage = partnerInterviewService
                .listMyInterviewRequests(partnerEmail, statusFilter, page, size);

        String currentInterviewsUrl = "/partner/interviews?status=" + statusFilter
                + "&page=" + interviewPage.getNumber() + "&size=" + interviewPage.getSize();

        model.addAttribute("interviewPage", interviewPage);
        model.addAttribute("statusFilter", statusFilter != null ? statusFilter.toUpperCase() : "ALL");
        model.addAttribute("totalCount", partnerInterviewService.countMyRequests(partnerEmail));
        model.addAttribute("pendingCount", partnerInterviewService.countMyRequestsByStatus(partnerEmail, InterviewStatus.PENDING));
        model.addAttribute("forwardedCount", partnerInterviewService.countMyRequestsByStatus(partnerEmail, InterviewStatus.FORWARDED));
        model.addAttribute("acceptedCount", partnerInterviewService.countMyRequestsByStatus(partnerEmail, InterviewStatus.ACCEPTED));
        model.addAttribute("declinedCount", partnerInterviewService.countMyRequestsByStatus(partnerEmail, InterviewStatus.DECLINED));
        model.addAttribute("shortlistTotalCount", partnerShortlistService.countMyShortlist(partnerEmail));
        model.addAttribute("currentInterviewsUrl", currentInterviewsUrl);
        model.addAttribute("currentPartnerEmail", partnerEmail);
        return "partner/interviews";
    }

    @PostMapping("/candidates/{id}/interview-request")
    public String submitInterviewRequest(
            @PathVariable("id") Long profileId,
            @Valid @ModelAttribute("interviewRequestForm") InterviewRequestFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "backUrl", required = false) String backUrl,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            Model model) {

        String partnerEmail = authentication.getName();

        // Kiểm tra thời gian đề xuất phải sau thời điểm hiện tại
        if (!bindingResult.hasFieldErrors("proposedTime") && form.getProposedTime() != null) {
            if (!form.getProposedTime().isAfter(LocalDateTime.now())) {
                bindingResult.rejectValue("proposedTime", "proposedTime.future",
                        "Thời gian đề xuất phỏng vấn phải sau thời điểm hiện tại");
            }
        }

        if (bindingResult.hasErrors()) {
            ProfilePreviewDto preview = candidateSearchService.getPublicCandidateDetail(profileId);
            String safeBackUrl = (backUrl != null && (backUrl.startsWith("/partner/candidates")
                    || backUrl.startsWith("/partner/shortlist")
                    || backUrl.startsWith("/partner/interviews")))
                    ? backUrl
                    : "/partner/candidates";
            ShortlistItem shortlistItem = partnerShortlistService.findShortlistItem(partnerEmail, profileId).orElse(null);
            InterviewRequest activeRequest = partnerInterviewService.findActiveRequest(partnerEmail, profileId).orElse(null);

            model.addAttribute("preview", preview);
            model.addAttribute("backUrl", safeBackUrl);
            model.addAttribute("currentDetailUrl", "/partner/candidates/" + profileId);
            model.addAttribute("shortlistItem", shortlistItem);
            model.addAttribute("shortlistTotalCount", partnerShortlistService.countMyShortlist(partnerEmail));
            model.addAttribute("activeInterviewRequest", activeRequest);
            model.addAttribute("interviewTotalCount", partnerInterviewService.countMyRequests(partnerEmail));
            model.addAttribute("currentPartnerEmail", partnerEmail);
            return "partner/candidate-detail";
        }

        try {
            partnerInterviewService.createInterviewRequest(partnerEmail, profileId, form);
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã gửi yêu cầu phỏng vấn cho vị trí [" + form.getPositionTitle().trim()
                            + "] thành công! Bạn có thể theo dõi trạng thái phản hồi bên dưới.");
            return "redirect:/partner/interviews";
        } catch (BusinessException ex) {
            FlashMessageHelper.addWarning(redirectAttributes, ex.getMessage());
            return "redirect:/partner/candidates/" + profileId;
        }
    }

    @PostMapping("/interviews/{id}/cancel")
    public String cancelInterviewRequest(
            @PathVariable("id") Long requestId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String partnerEmail = authentication.getName();
        try {
            partnerInterviewService.cancelMyPendingRequest(partnerEmail, requestId);
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã hủy yêu cầu phỏng vấn thành công! Bạn có thể gửi yêu cầu mới nếu cần.");
        } catch (BusinessException ex) {
            FlashMessageHelper.addWarning(redirectAttributes, ex.getMessage());
        }
        return "redirect:/partner/interviews";
    }
}
