package com.talentlink.talentlink.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.talentlink.talentlink.config.CustomAuthenticationFailureHandler;
import com.talentlink.talentlink.config.RoleBasedAuthenticationSuccessHandler;
import com.talentlink.talentlink.config.SecurityConfig;
import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import com.talentlink.talentlink.service.CustomUserDetailsService;
import com.talentlink.talentlink.service.NotificationService;
import com.talentlink.talentlink.service.PartnerApiKeyService;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * MockMvc Test cho REST API Đối tác GET /api/candidates (xác thực X-API-Key) & Swagger UI (Task T4E7AC1).
 */
@WebMvcTest(controllers = {CandidateApiController.class, SwaggerApiDocController.class})
@Import({SecurityConfig.class, RoleBasedAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
class PartnerCandidateApiMockMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @MockitoBean private PartnerCandidateSearchService candidateSearchService;
    @MockitoBean private PartnerApiKeyService partnerApiKeyService;
    @MockitoBean private NotificationService notificationService;

    @MockitoBean private CustomUserDetailsService customUserDetailsService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ProfileRepository profileRepository;
    @MockitoBean private EducationRepository educationRepository;
    @MockitoBean private SkillRepository skillRepository;
    @MockitoBean private ProfileSkillRepository profileSkillRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("T4E7AC1-1 (MockMvc): GET /api/candidates thiếu header X-API-Key bị chặn 401 Unauthorized JSON")
    void getCandidates_WithoutApiKey_Returns401Json() throws Exception {
        mockMvc.perform(get("/api/candidates"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", containsString("X-API-Key")));
    }

    @Test
    @DisplayName("T4E7AC1-2 (MockMvc): GET /api/candidates với X-API-Key sai bị chặn 401 Unauthorized JSON")
    void getCandidates_WithInvalidApiKey_Returns401Json() throws Exception {
        when(partnerApiKeyService.authenticateByApiKey("wrong-key")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/candidates")
                        .header(PartnerApiKeyService.API_KEY_HEADER, "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    @DisplayName("T4E7AC1-3 (MockMvc): GET /api/candidates với X-API-Key hợp lệ trả JSON phân trang đúng bộ lọc & ẩn Email/SĐT")
    void getCandidates_WithValidPartnerApiKey_ReturnsPaginatedFilteredJson() throws Exception {
        User partner = new User();
        partner.setId(2L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setRole("PARTNER");
        partner.setLocked(false);

        when(partnerApiKeyService.authenticateByApiKey(PartnerApiKeyService.DEMO_PARTNER_API_KEY))
                .thenReturn(Optional.of(partner));

        StudentSkillViewDto javaSkill = new StudentSkillViewDto(
                10L, 1L, "Java", "Ngôn ngữ", 5, "Chuyên gia", "Thành thạo Java 17");
        CandidateCardDto card = new CandidateCardDto(
                55L,
                "Nguyễn Văn An",
                null,
                "A",
                "Java Spring Boot Intern",
                "Hà Nội",
                "Sinh viên năm cuối Kỹ thuật Phần mềm.",
                85,
                LocalDateTime.of(2026, 12, 10, 14, 0),
                List.of(javaSkill));

        when(candidateSearchService.searchPublicCandidates(any(CandidateSearchFilterDto.class)))
                .thenReturn(new PageImpl<>(List.of(card), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/candidates")
                        .header(PartnerApiKeyService.API_KEY_HEADER, PartnerApiKeyService.DEMO_PARTNER_API_KEY)
                        .param("keyword", "Java")
                        .param("location", "Hà Nội")
                        .param("skillIds", "1", "3")
                        .param("minLevel", "4")
                        .param("sortBy", "completeness")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].profileId", is(55)))
                .andExpect(jsonPath("$.content[0].fullName", is("Nguyễn Văn An")))
                .andExpect(jsonPath("$.content[0].headline", is("Java Spring Boot Intern")))
                .andExpect(jsonPath("$.content[0].location", is("Hà Nội")))
                .andExpect(jsonPath("$.content[0].completenessScore", is(85)))
                .andExpect(jsonPath("$.content[0].skills[0].name", is("Java")))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(5)))
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.appliedFilters.keyword", is("Java")))
                .andExpect(jsonPath("$.appliedFilters.location", is("Hà Nội")))
                .andExpect(jsonPath("$.appliedFilters.minLevel", is(4)))
                .andExpect(jsonPath("$.appliedFilters.sortBy", is("completeness")))
                .andExpect(content().string(not(containsString("\"email\""))))
                .andExpect(content().string(not(containsString("\"phone\""))));

        ArgumentCaptor<CandidateSearchFilterDto> captor = ArgumentCaptor.forClass(CandidateSearchFilterDto.class);
        verify(candidateSearchService).searchPublicCandidates(captor.capture());
        CandidateSearchFilterDto captured = captor.getValue();
        assertEquals("Java", captured.getKeyword());
        assertEquals("Hà Nội", captured.getLocation());
        assertEquals(List.of(1L, 3L), captured.getSkillIds());
        assertEquals(4, captured.getMinLevel());
        assertEquals("completeness", captured.getSortBy());
        assertEquals(0, captured.getPage());
        assertEquals(5, captured.getSize());
    }

    @Test
    @DisplayName("T4E7AC1-4 (MockMvc): Tài liệu OpenAPI 3.0.3 (/v3/api-docs) và Swagger UI (/swagger-ui.html) hoạt động công khai")
    void openApiDocsAndSwaggerUi_AreAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi", is("3.0.3")))
                .andExpect(jsonPath("$.info.title", containsString("TalentLink")))
                .andExpect(jsonPath("$.components.securitySchemes.ApiKeyAuth.name", is("X-API-Key")))
                .andExpect(jsonPath("$.paths['/api/candidates'].get.operationId", is("searchPublicCandidates")));

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("SwaggerUIBundle")))
                .andExpect(content().string(containsString("/v3/api-docs")));
    }
}
