package com.talentlink.talentlink.service;

import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý và xác thực API Key của Đối tác cho REST API /api/candidates (Task T4E7AC1):
 * - Mỗi công ty đối tác có một API Key duy nhất (tiền tố "tlk_") lưu trong bảng companies.
 * - Xác thực header X-API-Key: chỉ cho phép tài khoản vai trò PARTNER đang hoạt động (không bị khóa).
 * - Cho phép đối tác cấp mới / xoay vòng API Key bất kỳ lúc nào tại /partner/company.
 */
@Service
public class PartnerApiKeyService {

    public static final String API_KEY_HEADER = "X-API-Key";
    public static final String DEMO_PARTNER_EMAIL = "partner1@talentlink.demo";
    public static final String DEMO_PARTNER_API_KEY = "tlk_partner_demo_2026_secret_key";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public PartnerApiKeyService(CompanyRepository companyRepository, UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    /**
     * Xác thực giá trị API Key gửi qua header X-API-Key.
     * Chỉ hợp lệ khi API Key khớp 1 công ty và chủ sở hữu là PARTNER chưa bị khóa.
     */
    @Transactional(readOnly = true)
    public Optional<User> authenticateByApiKey(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.isBlank()) {
            return Optional.empty();
        }
        String trimmed = rawApiKey.trim();
        return companyRepository.findByApiKey(trimmed)
                .flatMap(company -> userRepository.findById(company.getUserId()))
                .filter(user -> "PARTNER".equalsIgnoreCase(user.getRole()) && !user.isLocked());
    }

    /**
     * Lấy API Key hiện tại của Đối tác; nếu chưa có thì tự động khởi tạo.
     */
    @Transactional
    public String getOrCreateApiKey(String partnerEmail) {
        User partner = requirePartner(partnerEmail);
        Company company = getOrCreateCompany(partner);
        if (company.getApiKey() == null || company.getApiKey().isBlank()) {
            company.setApiKey(DEMO_PARTNER_EMAIL.equalsIgnoreCase(partner.getEmail())
                    ? DEMO_PARTNER_API_KEY
                    : generateSecureApiKey());
            company.setUpdatedAt(LocalDateTime.now());
            companyRepository.save(company);
        }
        return company.getApiKey();
    }

    /**
     * Tạo lại (xoay vòng) API Key mới cho Đối tác; khóa cũ lập tức hết hiệu lực.
     */
    @Transactional
    public String regenerateApiKey(String partnerEmail) {
        User partner = requirePartner(partnerEmail);
        Company company = getOrCreateCompany(partner);
        String newKey = generateSecureApiKey();
        company.setApiKey(newKey);
        company.setUpdatedAt(LocalDateTime.now());
        companyRepository.save(company);
        return newKey;
    }

    /**
     * Khởi tạo sẵn Công ty & API Key mẫu cho partner1@talentlink.demo để dùng thử ngay trên Swagger UI / curl.
     */
    @Transactional
    public void ensureDemoPartnerApiKey() {
        userRepository.findByEmailIgnoreCase(DEMO_PARTNER_EMAIL).ifPresent(partner -> {
            Company company = getOrCreateCompany(partner);
            if (company.getApiKey() == null || company.getApiKey().isBlank()) {
                company.setApiKey(DEMO_PARTNER_API_KEY);
                company.setUpdatedAt(LocalDateTime.now());
                companyRepository.save(company);
            }
        });
    }

    public static String generateSecureApiKey() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return "tlk_" + HexFormat.of().formatHex(bytes);
    }

    private User requirePartner(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản Đối tác: " + email));
    }

    private Company getOrCreateCompany(User partner) {
        return companyRepository.findByUserId(partner.getId()).orElseGet(() -> {
            LocalDateTime now = LocalDateTime.now();
            Company created = new Company();
            created.setUserId(partner.getId());
            created.setCompanyName(
                    (partner.getFullName() != null && !partner.getFullName().isBlank())
                            ? partner.getFullName().trim()
                            : "Công ty Đối tác TalentLink");
            created.setIndustry("Phát triển phần mềm & Công nghệ thông tin");
            created.setCompanySize("50 – 200 nhân sự");
            created.setAddress("Hà Nội");
            created.setApiKey(DEMO_PARTNER_EMAIL.equalsIgnoreCase(partner.getEmail())
                    ? DEMO_PARTNER_API_KEY
                    : generateSecureApiKey());
            created.setCreatedAt(now);
            created.setUpdatedAt(now);
            return companyRepository.save(created);
        });
    }
}
