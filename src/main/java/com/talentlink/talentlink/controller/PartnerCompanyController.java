package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.PartnerCompanyDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.service.PartnerCompanyService;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller quản lý Thông tin công ty của Đối tác tại /partner/company (Task T4E7AB0):
 * - Xem & sửa: tên, lĩnh vực, quy mô, địa chỉ, website, giới thiệu.
 * - Tải / thay đổi / xóa Logo công ty (ảnh tối đa 2MB).
 */
@Controller
@RequestMapping("/partner/company")
public class PartnerCompanyController {

    private final PartnerCompanyService partnerCompanyService;

    public PartnerCompanyController(PartnerCompanyService partnerCompanyService) {
        this.partnerCompanyService = partnerCompanyService;
    }

    @GetMapping
    public String viewAndEditCompany(Authentication authentication, Model model) {
        String partnerEmail = authentication.getName();
        populateCompanyModel(partnerEmail, model);
        if (!model.containsAttribute("companyDto")) {
            model.addAttribute("companyDto", partnerCompanyService.buildFormDto(partnerEmail));
        }
        return "partner/company";
    }

    @PostMapping
    public String updateCompany(
            @Valid @ModelAttribute("companyDto") PartnerCompanyDto companyDto,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            Model model) {

        String partnerEmail = authentication.getName();
        if (bindingResult.hasErrors()) {
            populateCompanyModel(partnerEmail, model);
            return "partner/company";
        }

        Company updated = partnerCompanyService.updateMyCompany(partnerEmail, companyDto);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Cập nhật thông tin công ty [" + updated.getCompanyName() + "] thành công!");
        return "redirect:/partner/company";
    }

    @PostMapping("/logo")
    public String uploadCompanyLogo(
            @RequestParam(value = "logoFile", required = false) MultipartFile logoFile,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            Model model) {

        String partnerEmail = authentication.getName();
        Optional<String> validationError = partnerCompanyService.validateLogoFile(logoFile);
        if (validationError.isPresent()) {
            model.addAttribute("logoError", validationError.get());
            populateCompanyModel(partnerEmail, model);
            model.addAttribute("companyDto", partnerCompanyService.buildFormDto(partnerEmail));
            return "partner/company";
        }

        partnerCompanyService.updateCompanyLogo(partnerEmail, logoFile);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Đã tải lên và cập nhật Logo công ty thành công!");
        return "redirect:/partner/company";
    }

    @PostMapping("/logo/delete")
    public String deleteCompanyLogo(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String partnerEmail = authentication.getName();
        partnerCompanyService.deleteCompanyLogo(partnerEmail);
        FlashMessageHelper.addSuccess(redirectAttributes,
                "Đã xóa Logo công ty hiện tại thành công!");
        return "redirect:/partner/company";
    }

    private void populateCompanyModel(String partnerEmail, Model model) {
        User currentPartner = partnerCompanyService.getCurrentPartner(partnerEmail);
        Company company = partnerCompanyService.getOrCreateMyCompany(partnerEmail);
        model.addAttribute("currentPartner", currentPartner);
        model.addAttribute("company", company);
        model.addAttribute("companySizes", PartnerCompanyService.COMPANY_SIZES);
        model.addAttribute("industries", PartnerCompanyService.INDUSTRIES);
    }
}
