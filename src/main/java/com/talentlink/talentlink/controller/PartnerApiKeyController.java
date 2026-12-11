package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.service.PartnerApiKeyService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller cho phép Đối tác xoay vòng (tạo mới) API Key trên trang /partner/company (Task T4E7AC1).
 */
@Controller
@RequestMapping("/partner/company/api-key")
public class PartnerApiKeyController {

    private final PartnerApiKeyService partnerApiKeyService;

    public PartnerApiKeyController(PartnerApiKeyService partnerApiKeyService) {
        this.partnerApiKeyService = partnerApiKeyService;
    }

    @PostMapping("/regenerate")
    public String regenerateApiKey(Authentication authentication, RedirectAttributes redirectAttributes) {
        String partnerEmail = authentication.getName();
        partnerApiKeyService.regenerateApiKey(partnerEmail);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Đã tạo mới API Key thành công! Khóa cũ đã hết hiệu lực, hãy cập nhật header X-API-Key cho hệ thống tích hợp của bạn.");
        return "redirect:/partner/company";
    }
}
