package com.talentlink.talentlink.config;

import com.talentlink.talentlink.service.PartnerApiKeyService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Khởi tạo sẵn API Key mẫu cho Đối tác demo (partner1@talentlink.demo) sau khi seed tài khoản mặc định,
 * phục vụ kiểm thử nhanh REST API GET /api/candidates và Swagger UI (/swagger-ui.html) (Task T4E7AC1).
 */
@Component
@Order(100)
public class PartnerApiKeyInitializer implements ApplicationRunner {

    private final PartnerApiKeyService partnerApiKeyService;

    public PartnerApiKeyInitializer(PartnerApiKeyService partnerApiKeyService) {
        this.partnerApiKeyService = partnerApiKeyService;
    }

    @Override
    public void run(ApplicationArguments args) {
        partnerApiKeyService.ensureDemoPartnerApiKey();
    }
}
