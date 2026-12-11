package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.PartnerCompanyDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dịch vụ quản lý Thông tin công ty của Đối tác (Task T4E7AB0):
 * - Xem và sửa: tên công ty, lĩnh vực, quy mô, địa chỉ, website, giới thiệu.
 * - Tải / thay đổi Logo công ty (chỉ nhận ảnh JPG/PNG/WEBP, tối đa 2MB; thay logo tự xóa file cũ).
 */
@Service
public class PartnerCompanyService {

    private static final Logger log = LoggerFactory.getLogger(PartnerCompanyService.class);

    public static final long MAX_LOGO_SIZE_BYTES = 2L * 1024L * 1024L; // 2MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );
    private static final String LOGO_URL_PREFIX = "/company-logos/";

    public static final List<String> COMPANY_SIZES = List.of(
            "Dưới 50 nhân sự",
            "50 – 200 nhân sự",
            "200 – 500 nhân sự",
            "500 – 1.000 nhân sự",
            "Trên 1.000 nhân sự"
    );

    public static final List<String> INDUSTRIES = List.of(
            "Phát triển phần mềm & Công nghệ thông tin",
            "Fintech & Tài chính ngân hàng",
            "Trí tuệ nhân tạo (AI) & Dữ liệu lớn",
            "Thương mại điện tử (E-Commerce)",
            "Viễn thông & Hạ tầng số",
            "Giáo dục Công nghệ (EdTech)",
            "Game & Giải trí số",
            "Lĩnh vực khác"
    );

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final Path logoUploadDir;

    public PartnerCompanyService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            @Value("${app.upload.company-logo-dir:uploads/company-logos}") String logoDirPath) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.logoUploadDir = Paths.get(logoDirPath).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public User getCurrentPartner(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản Đối tác: " + email));
    }

    /**
     * Lấy thông tin công ty của Đối tác đang đăng nhập; tự khởi tạo bản ghi mặc định nếu chưa có.
     */
    @Transactional
    public Company getOrCreateMyCompany(String partnerEmail) {
        User partner = getCurrentPartner(partnerEmail);
        return companyRepository.findByUserId(partner.getId())
                .orElseGet(() -> {
                    LocalDateTime now = LocalDateTime.now();
                    Company company = new Company();
                    company.setUserId(partner.getId());
                    company.setCompanyName("Công ty của " + partner.getFullName());
                    company.setIndustry(INDUSTRIES.get(0));
                    company.setCompanySize(COMPANY_SIZES.get(1));
                    company.setAddress("Hà Nội, Việt Nam");
                    company.setDescription("Doanh nghiệp đối tác tuyển dụng trên nền tảng TalentLink.");
                    company.setApiKey(PartnerApiKeyService.DEMO_PARTNER_EMAIL.equalsIgnoreCase(partner.getEmail())
                            ? PartnerApiKeyService.DEMO_PARTNER_API_KEY
                            : PartnerApiKeyService.generateSecureApiKey());
                    company.setCreatedAt(now);
                    company.setUpdatedAt(now);
                    return companyRepository.save(company);
                });
    }

    @Transactional
    public PartnerCompanyDto buildFormDto(String partnerEmail) {
        Company company = getOrCreateMyCompany(partnerEmail);
        PartnerCompanyDto dto = new PartnerCompanyDto();
        dto.setCompanyName(company.getCompanyName());
        dto.setIndustry(company.getIndustry());
        dto.setCompanySize(company.getCompanySize());
        dto.setAddress(company.getAddress());
        dto.setWebsite(company.getWebsite());
        dto.setDescription(company.getDescription());
        return dto;
    }

    @Transactional
    public Company updateMyCompany(String partnerEmail, PartnerCompanyDto dto) {
        Company company = getOrCreateMyCompany(partnerEmail);
        company.setCompanyName(dto.getCompanyName().trim());
        company.setIndustry(dto.getIndustry().trim());
        company.setCompanySize(dto.getCompanySize().trim());
        company.setAddress(dto.getAddress().trim());
        company.setWebsite(dto.getWebsite() != null && !dto.getWebsite().isBlank() ? dto.getWebsite().trim() : null);
        company.setDescription(dto.getDescription().trim());
        company.setUpdatedAt(LocalDateTime.now());
        return companyRepository.save(company);
    }

    /**
     * Kiểm tra file Logo công ty tải lên:
     * - Chỉ nhận ảnh JPG / PNG / WEBP (kiểm tra cả đuôi file và Content-Type).
     * - Dung lượng tối đa 2MB.
     */
    public Optional<String> validateLogoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Optional.of("Vui lòng chọn file ảnh logo công ty (JPG, PNG hoặc WEBP, tối đa 2MB)");
        }

        if (file.getSize() > MAX_LOGO_SIZE_BYTES) {
            return Optional.of("Dung lượng logo vượt quá giới hạn tối đa 2MB! Vui lòng chọn ảnh nhỏ hơn 2MB");
        }

        String ext = extractExtension(file.getOriginalFilename());
        if (ext.isEmpty() || !ALLOWED_EXTENSIONS.contains(ext)) {
            return Optional.of("Định dạng logo không hợp lệ. Chỉ chấp nhận ảnh .jpg, .jpeg, .png hoặc .webp");
        }

        String contentType = file.getContentType() != null
                ? file.getContentType().trim().toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            return Optional.of("Content-Type không hợp lệ (" + contentType + "). Chỉ chấp nhận file ảnh JPG, PNG hoặc WEBP");
        }

        if ("png".equals(ext) && !"image/png".equals(contentType)) {
            return Optional.of("File có đuôi .png nhưng Content-Type không phải image/png");
        }
        if ("webp".equals(ext) && !"image/webp".equals(contentType)) {
            return Optional.of("File có đuôi .webp nhưng Content-Type không phải image/webp");
        }
        if (("jpg".equals(ext) || "jpeg".equals(ext))
                && !("image/jpeg".equals(contentType) || "image/jpg".equals(contentType))) {
            return Optional.of("File có đuôi .jpg/.jpeg nhưng Content-Type không phải image/jpeg");
        }

        return Optional.empty();
    }

    /**
     * Cập nhật Logo công ty mới (tối đa 2MB) và tự động xóa file logo cũ (nếu có).
     */
    @Transactional
    public Company updateCompanyLogo(String partnerEmail, MultipartFile logoFile) {
        Optional<String> validationError = validateLogoFile(logoFile);
        if (validationError.isPresent()) {
            throw new BusinessException(validationError.get(), "/partner/company");
        }

        Company company = getOrCreateMyCompany(partnerEmail);
        String oldLogoUrl = company.getLogoUrl();

        String ext = extractExtension(logoFile.getOriginalFilename());
        String newFileName = UUID.randomUUID() + "." + ext;

        try {
            Files.createDirectories(this.logoUploadDir);
            Path targetPath = this.logoUploadDir.resolve(newFileName).normalize();
            if (!targetPath.startsWith(this.logoUploadDir)) {
                throw new BusinessException("Đường dẫn lưu logo không hợp lệ!", "/partner/company");
            }
            try (InputStream inputStream = logoFile.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            log.error("Không thể lưu file logo công ty", ex);
            throw new BusinessException("Không thể lưu logo công ty lên hệ thống. Vui lòng thử lại!", "/partner/company");
        }

        deleteOldLogoFileIfPresent(oldLogoUrl);

        company.setLogoUrl(LOGO_URL_PREFIX + newFileName);
        company.setUpdatedAt(LocalDateTime.now());
        return companyRepository.save(company);
    }

    @Transactional
    public void deleteCompanyLogo(String partnerEmail) {
        Company company = getOrCreateMyCompany(partnerEmail);
        deleteOldLogoFileIfPresent(company.getLogoUrl());
        company.setLogoUrl(null);
        company.setUpdatedAt(LocalDateTime.now());
        companyRepository.save(company);
    }

    @Transactional(readOnly = true)
    public Resource loadLogoResource(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new ResourceNotFoundException("Không tìm thấy logo công ty.");
        }
        String cleanFileName = Paths.get(fileName).getFileName().toString();
        try {
            Path filePath = this.logoUploadDir.resolve(cleanFileName).normalize();
            if (!filePath.startsWith(this.logoUploadDir) || !Files.exists(filePath)) {
                throw new ResourceNotFoundException("Không tìm thấy file logo công ty trên hệ thống.");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("Không thể đọc file logo công ty.");
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Lỗi khi đọc file logo công ty.");
        }
    }

    public MediaType resolveLogoMediaType(String fileName) {
        String ext = extractExtension(fileName);
        if ("png".equals(ext)) {
            return MediaType.IMAGE_PNG;
        }
        if ("webp".equals(ext)) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.IMAGE_JPEG;
    }

    private void deleteOldLogoFileIfPresent(String oldLogoUrl) {
        if (oldLogoUrl == null || oldLogoUrl.isBlank()) {
            return;
        }
        String oldFileName = oldLogoUrl.startsWith(LOGO_URL_PREFIX)
                ? oldLogoUrl.substring(LOGO_URL_PREFIX.length())
                : Paths.get(oldLogoUrl).getFileName().toString();
        if (oldFileName.isBlank()) {
            return;
        }
        try {
            Path oldPath = this.logoUploadDir.resolve(Paths.get(oldFileName).getFileName().toString()).normalize();
            if (oldPath.startsWith(this.logoUploadDir)) {
                boolean deleted = Files.deleteIfExists(oldPath);
                log.info("[COMPANY LOGO] Đã xóa logo cũ [{}]: {}", oldFileName, deleted);
            }
        } catch (IOException ex) {
            log.warn("Không thể xóa file logo cũ [{}]", oldFileName, ex);
        }
    }

    private String extractExtension(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }
        String clean = Paths.get(filename).getFileName().toString();
        int dotIndex = clean.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == clean.length() - 1) {
            return "";
        }
        return clean.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
