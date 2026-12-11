package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit test cho PartnerApiKeyService (Task T4E7AC1 — Xác thực & quản lý API Key Đối tác).
 */
@ExtendWith(MockitoExtension.class)
class PartnerApiKeyServiceTest {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private UserRepository userRepository;

    private PartnerApiKeyService apiKeyService;

    @BeforeEach
    void setUp() {
        apiKeyService = new PartnerApiKeyService(companyRepository, userRepository);
    }

    @Test
    @DisplayName("T4E7AC1-5: Xác thực API Key hợp lệ cho PARTNER đang hoạt động; từ chối tài khoản bị khóa hoặc sai vai trò")
    void authenticateByApiKey_ValidatesPartnerRoleAndLockStatus() {
        Company company = new Company();
        company.setId(1L);
        company.setUserId(2L);
        company.setApiKey("tlk_valid_key_123");

        User activePartner = new User();
        activePartner.setId(2L);
        activePartner.setEmail("partner1@talentlink.demo");
        activePartner.setRole("PARTNER");
        activePartner.setLocked(false);

        when(companyRepository.findByApiKey("tlk_valid_key_123")).thenReturn(Optional.of(company));
        when(userRepository.findById(2L)).thenReturn(Optional.of(activePartner));

        Optional<User> authenticated = apiKeyService.authenticateByApiKey("tlk_valid_key_123");
        assertTrue(authenticated.isPresent());
        assertEquals("partner1@talentlink.demo", authenticated.get().getEmail());

        // Tài khoản bị khóa -> từ chối
        activePartner.setLocked(true);
        assertTrue(apiKeyService.authenticateByApiKey("tlk_valid_key_123").isEmpty());

        // Sai vai trò STUDENT -> từ chối
        activePartner.setLocked(false);
        activePartner.setRole("STUDENT");
        assertTrue(apiKeyService.authenticateByApiKey("tlk_valid_key_123").isEmpty());

        // Khóa rỗng -> từ chối
        assertTrue(apiKeyService.authenticateByApiKey("   ").isEmpty());
    }

    @Test
    @DisplayName("T4E7AC1-6: Xoay vòng (regenerateApiKey) sinh khóa mới định dạng tlk_ khác khóa cũ và lưu DB")
    void regenerateApiKey_ReplacesOldKeyAndSaves() {
        User partner = new User();
        partner.setId(2L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("Đối Tác Demo");
        partner.setRole("PARTNER");

        Company company = new Company();
        company.setId(1L);
        company.setUserId(2L);
        company.setApiKey(PartnerApiKeyService.DEMO_PARTNER_API_KEY);

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(companyRepository.findByUserId(2L)).thenReturn(Optional.of(company));
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

        String newKey = apiKeyService.regenerateApiKey("partner1@talentlink.demo");
        assertTrue(newKey.startsWith("tlk_"));
        assertNotEquals(PartnerApiKeyService.DEMO_PARTNER_API_KEY, newKey);
        assertEquals(newKey, company.getApiKey());
        verify(companyRepository).save(company);
    }
}
