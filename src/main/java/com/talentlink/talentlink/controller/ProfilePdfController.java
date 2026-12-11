package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.service.ProfilePdfExportService;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Controller xuất & tải Hồ sơ PDF chuẩn A4 từ template Thymeleaf (Task T4E7ABD — [Bonus] Xuất hồ sơ PDF):
 * - GET /me/profile/pdf            : Chỉ STUDENT — tải hồ sơ PDF đầy đủ của bản thân (có Email & SĐT).
 * - GET /partner/candidates/{id}/pdf: Chỉ PARTNER — tải hồ sơ PDF ứng viên Công khai (KHÔNG có Email & SĐT; không công khai trả 404).
 */
@Controller
public class ProfilePdfController {

    private final ProfilePdfExportService profilePdfExportService;

    public ProfilePdfController(ProfilePdfExportService profilePdfExportService) {
        this.profilePdfExportService = profilePdfExportService;
    }

    @GetMapping("/me/profile/pdf")
    public ResponseEntity<byte[]> downloadMyProfilePdf(Authentication authentication) {
        ProfilePdfExportService.ExportedPdf exported =
                profilePdfExportService.exportMyProfilePdf(authentication.getName());
        return buildPdfResponse(exported);
    }

    @GetMapping("/partner/candidates/{id}/pdf")
    public ResponseEntity<byte[]> downloadPublicCandidatePdf(@PathVariable("id") Long profileId) {
        ProfilePdfExportService.ExportedPdf exported =
                profilePdfExportService.exportPublicCandidatePdfForPartner(profileId);
        return buildPdfResponse(exported);
    }

    private ResponseEntity<byte[]> buildPdfResponse(ProfilePdfExportService.ExportedPdf exported) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(exported.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("X-PDF-Pages", String.valueOf(exported.pageCount()))
                .body(exported.pdfBytes());
    }
}
