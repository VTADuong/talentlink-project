package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.service.PartnerCompanyService;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Controller phục vụ hiển thị file Logo công ty của Đối tác (Task T4E7AB0).
 */
@Controller
public class CompanyLogoFileController {

    private final PartnerCompanyService partnerCompanyService;

    public CompanyLogoFileController(PartnerCompanyService partnerCompanyService) {
        this.partnerCompanyService = partnerCompanyService;
    }

    @GetMapping("/company-logos/{fileName:.+}")
    public ResponseEntity<Resource> serveCompanyLogo(@PathVariable("fileName") String fileName) {
        Resource resource = partnerCompanyService.loadLogoResource(fileName);
        MediaType mediaType = partnerCompanyService.resolveLogoMediaType(fileName);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
