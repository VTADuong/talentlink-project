package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.InterviewWorkflowViewDto;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.service.InterviewWorkflowService;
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
 * Controller Quản trị viên xử lý Yêu cầu phỏng vấn tại /admin/interviews (Task T4E7AB5):
 * - Xem toàn bộ yêu cầu phỏng vấn theo trạng thái (phân trang).
 * - Chuyển yêu cầu từ [Đã gửi (PENDING)] -> [Đã chuyển cho sinh viên (FORWARDED)].
 * - Hủy yêu cầu phỏng vấn (CANCELLED) khi cần thiết.
 */
@Controller
@RequestMapping("/admin/interviews")
public class AdminInterviewController {

    private final InterviewWorkflowService interviewWorkflowService;

    public AdminInterviewController(InterviewWorkflowService interviewWorkflowService) {
        this.interviewWorkflowService = interviewWorkflowService;
    }

    @GetMapping
    public String listAllInterviews(
            @RequestParam(value = "status", defaultValue = "ALL") String statusFilter,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "8") int size,
            Authentication authentication,
            Model model) {

        Page<InterviewWorkflowViewDto> interviewPage = interviewWorkflowService
                .listAllForAdmin(statusFilter, page, size);

        model.addAttribute("interviewPage", interviewPage);
        model.addAttribute("statusFilter", statusFilter != null ? statusFilter.toUpperCase() : "ALL");
        model.addAttribute("totalCount", interviewWorkflowService.countAllForAdmin());
        model.addAttribute("pendingCount", interviewWorkflowService.countByStatusForAdmin(InterviewStatus.PENDING));
        model.addAttribute("forwardedCount", interviewWorkflowService.countByStatusForAdmin(InterviewStatus.FORWARDED));
        model.addAttribute("acceptedCount", interviewWorkflowService.countByStatusForAdmin(InterviewStatus.ACCEPTED));
        model.addAttribute("declinedCount", interviewWorkflowService.countByStatusForAdmin(InterviewStatus.DECLINED));
        model.addAttribute("cancelledCount", interviewWorkflowService.countByStatusForAdmin(InterviewStatus.CANCELLED));
        model.addAttribute("currentAdminEmail", authentication != null ? authentication.getName() : "admin@talentlink.demo");
        return "admin/interviews";
    }

    @PostMapping("/{id}/forward")
    public String forwardToStudent(
            @PathVariable("id") Long requestId,
            @RequestParam(value = "adminNote", required = false) String adminNote,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            interviewWorkflowService.forwardToStudent(authentication.getName(), requestId, adminNote);
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Đã chuyển yêu cầu phỏng vấn #" + requestId + " cho Sinh viên thành công!");
        } catch (BusinessException ex) {
            FlashMessageHelper.addWarning(redirectAttributes, ex.getMessage());
        }
        return "redirect:/admin/interviews";
    }

    @PostMapping("/{id}/cancel")
    public String cancelInterviewRequest(
            @PathVariable("id") Long requestId,
            @RequestParam(value = "cancelReason", required = false) String cancelReason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            interviewWorkflowService.cancelByAdmin(authentication.getName(), requestId, cancelReason);
            FlashMessageHelper.addWarning(redirectAttributes,
                    "Đã hủy yêu cầu phỏng vấn #" + requestId + " thành công!");
        } catch (BusinessException ex) {
            FlashMessageHelper.addError(redirectAttributes, ex.getMessage());
        }
        return "redirect:/admin/interviews";
    }
}
