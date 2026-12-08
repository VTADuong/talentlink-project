package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.PartnerCompanyDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Unit Test cho Thông tin công ty của Đối tác & Upload Logo tối đa 2MB (Task T4E7AB0).
 */
@ExtendWith(MockitoExtension.class)
class PartnerCompanyServiceTest {

    @TempDir
    Path tempLogoDir;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CompanyRepository companyRepository;

    private PartnerCompanyService partnerCompanyService;

    @BeforeEach
    void setUp() {
        partnerCompanyService = new PartnerCompanyService(
                userRepository,
                companyRepository,
                tempLogoDir.toString()
        );
    }

    @Test
    @DisplayName("T4E7AB0-1: Cập nhật đầy đủ tên, lĩnh vực, quy mô, địa chỉ, website, giới thiệu công ty")
    void updateMyCompany_ValidDto_UpdatesAllCompanyFields() {
        User partner = new User();
        partner.setId(2L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("Đối Tác Demo");

        Company existing = new Company();
        existing.setId(10L);
        existing.setUserId(2L);
        existing.setCompanyName("Old Name");

        PartnerCompanyDto dto = new PartnerCompanyDto();
        dto.setCompanyName("Công ty Phần mềm Rikkei Demo");
        dto.setIndustry("Phát triển phần mềm & Công nghệ thông tin");
        dto.setCompanySize("200 – 500 nhân sự");
        dto.setAddress("Cầu Giấy, Hà Nội");
        dto.setWebsite("https://rikkei.example.com");
        dto.setDescription("Chuyên phát triển giải pháp chuyển đổi số cho doanh nghiệp.");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(companyRepository.findByUserId(2L)).thenReturn(Optional.of(existing));
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

        Company saved = partnerCompanyService.updateMyCompany("partner1@talentlink.demo", dto);

        assertEquals("Công ty Phần mềm Rikkei Demo", saved.getCompanyName());
        assertEquals("Phát triển phần mềm & Công nghệ thông tin", saved.getIndustry());
        assertEquals("200 – 500 nhân sự", saved.getCompanySize());
        assertEquals("Cầu Giấy, Hà Nội", saved.getAddress());
        assertEquals("https://rikkei.example.com", saved.getWebsite());
        assertEquals("Chuyên phát triển giải pháp chuyển đổi số cho doanh nghiệp.", saved.getDescription());
    }

    @Test
    @DisplayName("T4E7AB0-2: Kiểm tra Logo hợp lệ (PNG <= 2MB) vượt qua validate")
    void validateLogoFile_ValidPngUnder2Mb_ReturnsEmptyError() {
        MockMultipartFile validLogo = new MockMultipartFile(
                "logoFile", "company-logo.png", "image/png", new byte[1024]);

        Optional<String> error = partnerCompanyService.validateLogoFile(validLogo);
        assertTrue(error.isEmpty());
    }

    @Test
    @DisplayName("T4E7AB0-3: Chặn Logo vượt quá 2MB (Trường hợp lỗi)")
    void validateLogoFile_Exceeds2Mb_ReturnsSizeError() {
        byte[] oversized = new byte[(int) (PartnerCompanyService.MAX_LOGO_SIZE_BYTES + 10)];
        MockMultipartFile bigLogo = new MockMultipartFile(
                "logoFile", "huge-logo.png", "image/png", oversized);

        Optional<String> error = partnerCompanyService.validateLogoFile(bigLogo);
        assertTrue(error.isPresent());
        assertTrue(error.get().contains("2MB"));
    }

    @Test
    @DisplayName("T4E7AB0-4: Chặn Logo không phải file ảnh (ví dụ .pdf — Trường hợp lỗi)")
    void validateLogoFile_NonImagePdf_ReturnsFormatError() {
        MockMultipartFile pdfFile = new MockMultipartFile(
                "logoFile", "brochure.pdf", "application/pdf", new byte[512]);

        Optional<String> error = partnerCompanyService.validateLogoFile(pdfFile);
        assertTrue(error.isPresent());
        assertTrue(error.get().contains("Định dạng logo không hợp lệ"));
    }

    @Test
    @DisplayName("T4E7AB0-5: Tải Logo mới lưu file UUID và tự động xóa file Logo cũ trên ổ đĩa")
    void updateCompanyLogo_ReplacesOldLogo_DeletesOldFileAndSavesNewFile() throws Exception {
        Path oldFile = tempLogoDir.resolve("old-logo-uuid.png");
        Files.writeString(oldFile, "old-logo-bytes");
        assertTrue(Files.exists(oldFile));

        User partner = new User();
        partner.setId(2L);
        partner.setEmail("partner1@talentlink.demo");

        Company company = new Company();
        company.setId(10L);
        company.setUserId(2L);
        company.setLogoUrl("/company-logos/old-logo-uuid.png");

        MockMultipartFile newLogo = new MockMultipartFile(
                "logoFile", "new-logo.jpg", "image/jpeg", new byte[]{1, 2, 3, 4});

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(companyRepository.findByUserId(2L)).thenReturn(Optional.of(company));
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

        Company updated = partnerCompanyService.updateCompanyLogo("partner1@talentlink.demo", newLogo);

        assertNotNull(updated.getLogoUrl());
        assertTrue(updated.getLogoUrl().startsWith("/company-logos/"));
        assertTrue(updated.getLogoUrl().endsWith(".jpg"));
        assertFalse(Files.exists(oldFile), "File logo cũ phải bị xóa sau khi thay logo mới");
    }
}
