package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.User;
import java.text.Normalizer;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Dịch vụ Xuất hồ sơ PDF từ template Thymeleaf (Task T4E7ABD — [Bonus] Xuất hồ sơ PDF):
 * - Render HTML từ template `templates/pdf/profile-cv.html` qua Thymeleaf TemplateEngine.
 * - Xuất PDF chuẩn A4 tiếng Việt đúng font TrueType, tối đa 2 trang với hồ sơ thông thường.
 * - Bản Sinh viên tự tải (/me/profile/pdf): có đầy đủ thông tin liên hệ.
 * - Bản Đối tác tải (/partner/candidates/{id}/pdf): tuyệt đối KHÔNG chứa Email & Số điện thoại.
 */
@Service
public class ProfilePdfExportService {

    private static final String PDF_TEMPLATE_NAME = "pdf/profile-cv";

    private final ProfilePreviewService profilePreviewService;
    private final MyProfileService myProfileService;
    private final PartnerCandidateSearchService partnerCandidateSearchService;
    private final TemplateEngine templateEngine;
    private final VietnamesePdfRenderer pdfRenderer;

    public ProfilePdfExportService(
            ProfilePreviewService profilePreviewService,
            MyProfileService myProfileService,
            PartnerCandidateSearchService partnerCandidateSearchService,
            TemplateEngine templateEngine,
            VietnamesePdfRenderer pdfRenderer) {
        this.profilePreviewService = profilePreviewService;
        this.myProfileService = myProfileService;
        this.partnerCandidateSearchService = partnerCandidateSearchService;
        this.templateEngine = templateEngine;
        this.pdfRenderer = pdfRenderer;
    }

    public record ExportedPdf(String fileName, byte[] pdfBytes, int pageCount, String renderedHtml) {
    }

    /**
     * Sinh viên xuất hồ sơ PDF của chính mình (có đầy đủ Email & Số điện thoại).
     */
    @Transactional(readOnly = true)
    public ExportedPdf exportMyProfilePdf(String studentEmail) {
        ProfilePreviewDto preview = profilePreviewService.getMyProfilePreview(studentEmail);
        User currentUser = myProfileService.getCurrentUser(studentEmail);

        String html = renderCvHtml(
                preview,
                true,
                currentUser != null ? currentUser.getEmail() : studentEmail,
                currentUser != null ? currentUser.getPhone() : null
        );
        VietnamesePdfRenderer.PdfRenderResult result = pdfRenderer.renderHtmlToPdf(html);
        String fileName = buildSafePdfFileName("HoSo-TalentLink-" + preview.getFullName());
        return new ExportedPdf(fileName, result.pdfBytes(), result.pageCount(), html);
    }

    /**
     * Đối tác xuất hồ sơ PDF của ứng viên Công khai (tuyệt đối KHÔNG có Email & Số điện thoại;
     * hồ sơ không công khai sẽ tự động ném ResourceNotFoundException -> 404).
     */
    @Transactional(readOnly = true)
    public ExportedPdf exportPublicCandidatePdfForPartner(Long profileId) {
        ProfilePreviewDto preview = partnerCandidateSearchService.getPublicCandidateDetail(profileId);

        String html = renderCvHtml(preview, false, null, null);
        VietnamesePdfRenderer.PdfRenderResult result = pdfRenderer.renderHtmlToPdf(html);
        String fileName = buildSafePdfFileName("UngVien-TalentLink-" + preview.getFullName());
        return new ExportedPdf(fileName, result.pdfBytes(), result.pageCount(), html);
    }

    String renderCvHtml(
            ProfilePreviewDto preview,
            boolean includeContactInfo,
            String contactEmail,
            String contactPhone) {
        Context ctx = new Context(Locale.forLanguageTag("vi-VN"));
        ctx.setVariable("preview", preview);
        ctx.setVariable("includeContactInfo", includeContactInfo);
        ctx.setVariable("contactEmail", includeContactInfo ? contactEmail : null);
        ctx.setVariable("contactPhone", includeContactInfo ? contactPhone : null);
        return templateEngine.process(PDF_TEMPLATE_NAME, ctx);
    }

    private String buildSafePdfFileName(String rawName) {
        String normalized = Normalizer.normalize(rawName != null ? rawName : "TalentLink-CV", Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replaceAll("[^a-zA-Z0-9\\-_]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
        if (normalized.isBlank()) {
            normalized = "TalentLink-CV";
        }
        return normalized + ".pdf";
    }
}
