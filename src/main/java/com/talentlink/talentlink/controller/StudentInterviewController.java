package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.InterviewWorkflowViewDto;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.service.InterviewWorkflowService;
import java.time.format.DateTimeFormatter;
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
 * Controller Sinh viên xem và phản hồi Yêu cầu phỏng vấn tại /me/interviews (Task T4E7AB5):
 * - Sinh viên chỉ thấy các yêu cầu liên quan tới hồ sơ của mình đã được Admin chuyển (FORWARDED trở đi).
 * - Chấp nhận (FORWARDED -> ACCEPTED) -> tự động CHỐT LỊCH HẸN (scheduledAt).
 * - Từ chối (FORWARDED -> DECLINED) -> bắt buộc nhập lý do từ chối.
 */
@Controller
@RequestMapping("/me/interviews")
public class StudentInterviewController {

    private static final DateTimeFormatter SCHEDULE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final InterviewWorkflowService interviewWorkflowService;

    public StudentInterviewController(InterviewWorkflowService interviewWorkflowService) {
        this.interviewWorkflowService = interviewWorkflowService;
    }

    @GetMapping
    public String listMyInterviews(
            @RequestParam(value = "status", defaultValue = "ALL") String statusFilter,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "8") int size,
            Authentication authentication,
            Model model) {

        String studentEmail = authentication.getName();
        Page<InterviewWorkflowViewDto> interviewPage = interviewWorkflowService
                .listForStudent(studentEmail, statusFilter, page, size);

        model.addAttribute("interviewPage", interviewPage);
        model.addAttribute("statusFilter", statusFilter != null ? statusFilter.toUpperCase() : "ALL");
        model.addAttribute("totalCount", interviewWorkflowService.countVisibleForStudent(studentEmail));
        model.addAttribute("forwardedCount", interviewWorkflowService.countForStudentByStatus(studentEmail, InterviewStatus.FORWARDED));
        model.addAttribute("acceptedCount", interviewWorkflowService.countForStudentByStatus(studentEmail, InterviewStatus.ACCEPTED));
        model.addAttribute("declinedCount", interviewWorkflowService.countForStudentByStatus(studentEmail, InterviewStatus.DECLINED));
        model.addAttribute("currentStudentEmail", studentEmail);
        return "me/interviews";
    }

    @PostMapping("/{id}/accept")
    public String acceptInterview(
            @PathVariable("id") Long requestId,
            @RequestParam(value = "responseNote", required = false) String responseNote,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            InterviewRequest accepted = interviewWorkflowService.acceptByStudent(
                    authentication.getName(), requestId, responseNote);
            String scheduledLabel = accepted.getScheduledAt() != null
                    ? accepted.getScheduledAt().format(SCHEDULE_FMT)
                    : "";
            FlashMessageHelper.addSuccess(redirectAttributes,
                    "Bạn đã chấp nhận lời mời phỏng vấn và CHỐT LỊCH HẸN vào lúc " + scheduledLabel + "!");
        } catch (BusinessException ex) {
            FlashMessageHelper.addWarning(redirectAttributes, ex.getMessage());
        }
        return "redirect:/me/interviews";
    }

    @PostMapping("/{id}/decline")
    public String declineInterview(
            @PathVariable("id") Long requestId,
            @RequestParam(value = "declineReason", required = false) String declineReason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            interviewWorkflowService.declineByStudent(authentication.getName(), requestId, declineReason);
            FlashMessageHelper.addWarning(redirectAttributes,
                    "Bạn đã từ chối lời mời phỏng vấn và gửi kèm lý do tới Đối tác.");
        } catch (BusinessException ex) {
            FlashMessageHelper.addError(redirectAttributes, ex.getMessage());
        }
        return "redirect:/me/interviews";
    }
}
