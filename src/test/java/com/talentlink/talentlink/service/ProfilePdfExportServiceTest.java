package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.Certificate;
import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.Project;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Unit test cho ProfilePdfExportService & VietnamesePdfRenderer (Task T4E7ABD — [Bonus] Xuất hồ sơ PDF):
 * - Render trực tiếp template Thymeleaf thật (templates/pdf/profile-cv.html).
 * - Kiểm tra file PDF hợp lệ (%PDF-1.4 ... %%EOF), đúng tiếng Việt, tối đa 2 trang A4.
 * - Kiểm tra bản Đối tác tải tuyệt đối KHÔNG chứa Email & Số điện thoại.
 */
@ExtendWith(MockitoExtension.class)
class ProfilePdfExportServiceTest {

    @Mock private ProfilePreviewService profilePreviewService;
    @Mock private MyProfileService myProfileService;
    @Mock private PartnerCandidateSearchService partnerCandidateSearchService;

    private ProfilePdfExportService pdfExportService;
    private ProfilePreviewDto samplePreview;
    private User sampleStudent;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);

        VietnamesePdfRenderer renderer = new VietnamesePdfRenderer();
        pdfExportService = new ProfilePdfExportService(
                profilePreviewService, myProfileService, partnerCandidateSearchService, templateEngine, renderer);

        sampleStudent = new User();
        sampleStudent.setId(10L);
        sampleStudent.setEmail("student01@talentlink.demo");
        sampleStudent.setFullName("Nguyễn Thị Ánh Dương");
        sampleStudent.setPhone("0912345678");

        Education edu = new Education();
        edu.setSchoolName("Đại học Công Nghệ Hà Nội");
        edu.setDegree("Kỹ sư");
        edu.setMajor("Kỹ thuật Phần mềm");
        edu.setGpa(new BigDecimal("3.65"));
        edu.setStartDate(LocalDate.of(2022, 9, 1));
        edu.setEndDate(LocalDate.of(2026, 6, 30));
        edu.setDescription("Đạt học bổng khuyến khích học tập 4 kỳ liên tiếp.");

        Project proj = new Project();
        proj.setProjectName("Hệ thống Kết nối Tuyển dụng TalentLink");
        proj.setRoleInProject("Backend Developer");
        proj.setTechStack("Java 17, Spring Boot, MySQL, Flyway, Bootstrap 5");
        proj.setDescription("Xây dựng nền tảng kết nối sinh viên và doanh nghiệp tuyển dụng chuẩn bảo mật.");
        proj.setGithubUrl("https://github.com/VTADuong/talentlink-project");

        Certificate cert = new Certificate();
        cert.setCertificateName("Chứng chỉ Lập trình Java Spring Boot");
        cert.setIssuingOrganization("Rikkei Academy");
        cert.setIssueDate(LocalDate.of(2026, 5, 20));

        Map<String, List<StudentSkillViewDto>> groupedSkills = new LinkedHashMap<>();
        groupedSkills.put("Ngôn ngữ", List.of(
                new StudentSkillViewDto(1L, 1L, "Java", "Ngôn ngữ", 4, "Thành thạo", "")));
        groupedSkills.put("Framework", List.of(
                new StudentSkillViewDto(2L, 3L, "Spring Boot", "Framework", 4, "Thành thạo", "")));

        samplePreview = new ProfilePreviewDto(
                100L, "Nguyễn Thị Ánh Dương", null, "D", LocalDate.of(2004, 5, 15),
                "Java Backend Fresher", "Hà Nội",
                "Sinh viên năm cuối đam mê phát triển hệ thống backend hiệu năng cao bằng Java & Spring Boot.",
                1, "PUBLIC", true, "APPROVED",
                List.of(edu), groupedSkills, List.of(proj), List.of(cert));
    }

    @Test
    @DisplayName("T4E7ABD-1: Sinh viên xuất PDF từ template Thymeleaf — hợp lệ %PDF-1.4, tiếng Việt đầy đủ, <= 2 trang, có thông tin liên hệ")
    void exportMyProfilePdf_StudentGetsValidPdfWithContactAndMax2Pages() {
        when(profilePreviewService.getMyProfilePreview("student01@talentlink.demo")).thenReturn(samplePreview);
        when(myProfileService.getCurrentUser("student01@talentlink.demo")).thenReturn(sampleStudent);

        ProfilePdfExportService.ExportedPdf exported = pdfExportService.exportMyProfilePdf("student01@talentlink.demo");

        assertNotNull(exported);
        assertTrue(exported.fileName().endsWith(".pdf"));
        assertTrue(exported.pageCount() >= 1 && exported.pageCount() <= 2);
        assertTrue(exported.renderedHtml().contains("Nguyễn Thị Ánh Dương"));
        assertTrue(exported.renderedHtml().contains("student01@talentlink.demo"));
        assertTrue(exported.renderedHtml().contains("0912345678"));

        String pdfHeader = new String(exported.pdfBytes(), 0, 8, StandardCharsets.US_ASCII);
        String pdfTail = new String(exported.pdfBytes(), exported.pdfBytes().length - 16, 16, StandardCharsets.US_ASCII);
        assertTrue(pdfHeader.startsWith("%PDF-1.4"));
        assertTrue(pdfTail.contains("%%EOF"));
    }

    @Test
    @DisplayName("T4E7ABD-2: Bản Đối tác tải PDF KHÔNG có Email & Số điện thoại, hợp lệ %PDF-1.4 và <= 2 trang")
    void exportPublicCandidatePdfForPartner_HidesContactInfoAndProducesValidPdf() {
        when(partnerCandidateSearchService.getPublicCandidateDetail(100L)).thenReturn(samplePreview);

        ProfilePdfExportService.ExportedPdf exported = pdfExportService.exportPublicCandidatePdfForPartner(100L);

        assertNotNull(exported);
        assertTrue(exported.pageCount() >= 1 && exported.pageCount() <= 2);
        assertTrue(exported.renderedHtml().contains("Nguyễn Thị Ánh Dương"));
        assertFalse(exported.renderedHtml().contains("student01@talentlink.demo"));
        assertFalse(exported.renderedHtml().contains("0912345678"));
        assertTrue(exported.renderedHtml().contains("ẩn để bảo vệ quyền riêng tư"));

        String pdfHeader = new String(exported.pdfBytes(), 0, 8, StandardCharsets.US_ASCII);
        assertTrue(pdfHeader.startsWith("%PDF-1.4"));
    }

    @Test
    @DisplayName("T4E7ABD-3: Đối tác tải PDF hồ sơ không Công khai bị chặn 404 ResourceNotFoundException")
    void exportPublicCandidatePdfForPartner_NonPublicThrows404() {
        when(partnerCandidateSearchService.getPublicCandidateDetail(999L))
                .thenThrow(new ResourceNotFoundException("Hồ sơ ứng viên công khai", 999L));

        assertThrows(ResourceNotFoundException.class,
                () -> pdfExportService.exportPublicCandidatePdfForPartner(999L));
    }

    @Test
    @DisplayName("T4E7ABD-4: Hồ sơ nhiều dự án & học vấn tự phân trang gọn gàng, không vượt quá 2 trang A4")
    void exportPdf_LongProfileCapsAtMax2Pages() {
        List<Project> manyProjects = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            Project p = new Project();
            p.setProjectName("Dự án mẫu số " + i + " — Hệ thống quản trị doanh nghiệp");
            p.setRoleInProject("Backend Developer");
            p.setTechStack("Java 17, Spring Boot, MySQL, Redis, Docker");
            p.setDescription("Xây dựng API RESTful hiệu năng cao, tối ưu truy vấn SQL và viết kiểm thử tự động JUnit 5 cho hệ thống doanh nghiệp lớn.");
            p.setGithubUrl("https://github.com/VTADuong/project-" + i);
            manyProjects.add(p);
        }
        ProfilePreviewDto longPreview = new ProfilePreviewDto(
                100L, "Nguyễn Thị Ánh Dương", null, "D", LocalDate.of(2004, 5, 15),
                "Java Backend Fresher", "Hà Nội", samplePreview.getBio(),
                1, "PUBLIC", true, "APPROVED",
                samplePreview.getEducations(), samplePreview.getGroupedSkills(),
                manyProjects, samplePreview.getCertificates());

        when(partnerCandidateSearchService.getPublicCandidateDetail(100L)).thenReturn(longPreview);

        ProfilePdfExportService.ExportedPdf exported = pdfExportService.exportPublicCandidatePdfForPartner(100L);

        assertTrue(exported.pageCount() >= 1 && exported.pageCount() <= VietnamesePdfRenderer.MAX_PAGES);
        assertTrue(exported.pdfBytes().length > 5000);
    }
}
