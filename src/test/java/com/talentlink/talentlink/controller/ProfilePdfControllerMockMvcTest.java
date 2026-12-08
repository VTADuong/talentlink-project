package com.talentlink.talentlink.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.talentlink.talentlink.config.CustomAuthenticationFailureHandler;
import com.talentlink.talentlink.config.RoleBasedAuthenticationSuccessHandler;
import com.talentlink.talentlink.config.SecurityConfig;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.CustomUserDetailsService;
import com.talentlink.talentlink.service.ProfilePdfExportService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Kiểm thử MockMvc cho tính năng Xuất hồ sơ PDF (Task T4E7ABD — [Bonus] Xuất hồ sơ PDF).
 */
@WebMvcTest(controllers = {
        ProfilePdfController.class,
        ErrorPageController.class
})
@Import({
        SecurityConfig.class,
        RoleBasedAuthenticationSuccessHandler.class,
        CustomAuthenticationFailureHandler.class,
        GlobalExceptionHandler.class
})
class ProfilePdfControllerMockMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private ProfilePdfExportService profilePdfExportService;

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ProfileRepository profileRepository;
    @MockitoBean private EducationRepository educationRepository;
    @MockitoBean private SkillRepository skillRepository;
    @MockitoBean private ProfileSkillRepository profileSkillRepository;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("T4E7ABD-5 (MockMvc): STUDENT tải /me/profile/pdf trả application/pdf; PARTNER bị chặn 403")
    void studentDownloadMyPdf_ReturnsPdfAndBlocksPartner() throws Exception {
        byte[] dummyPdf = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
        when(profilePdfExportService.exportMyProfilePdf("student01@talentlink.demo"))
                .thenReturn(new ProfilePdfExportService.ExportedPdf("HoSo-TalentLink.pdf", dummyPdf, 1, "<html/>"));

        mockMvc.perform(get("/me/profile/pdf")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("HoSo-TalentLink.pdf")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-PDF-Pages", "1"));

        mockMvc.perform(get("/me/profile/pdf")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }

    @Test
    @DisplayName("T4E7ABD-6 (MockMvc): PARTNER tải /partner/candidates/{id}/pdf trả PDF ẩn liên hệ; không công khai trả 404; STUDENT bị 403")
    void partnerDownloadCandidatePdf_PublicReturnsPdf_NonPublicReturns404_StudentForbidden() throws Exception {
        byte[] dummyPdf = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
        when(profilePdfExportService.exportPublicCandidatePdfForPartner(10L))
                .thenReturn(new ProfilePdfExportService.ExportedPdf("UngVien-TalentLink.pdf", dummyPdf, 2, "<html/>"));
        when(profilePdfExportService.exportPublicCandidatePdfForPartner(99L))
                .thenThrow(new ResourceNotFoundException("Hồ sơ ứng viên công khai", 99L));

        mockMvc.perform(get("/partner/candidates/10/pdf")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("UngVien-TalentLink.pdf")))
                .andExpect(header().string("X-PDF-Pages", "2"));

        mockMvc.perform(get("/partner/candidates/99/pdf")
                        .with(user("partner1@talentlink.demo").roles("PARTNER")))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));

        mockMvc.perform(get("/partner/candidates/10/pdf")
                        .with(user("student01@talentlink.demo").roles("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/error/403"));
    }
}
