package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.dto.CandidateApiItemDto;
import com.talentlink.talentlink.dto.CandidateApiPageResponseDto;
import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.service.PartnerCandidateSearchService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API tra cứu ứng viên Công khai cho Đối tác (Task T4E7AC1):
 * - Endpoint: GET /api/candidates (JSON, phân trang, cùng đầy đủ bộ lọc với trang /partner/candidates).
 * - Xác thực stateless bằng header X-API-Key của Đối tác (PartnerApiKeyAuthFilter).
 * - Chỉ trả về hồ sơ Công khai (APPROVED + PUBLIC + openToWork), tuyệt đối không lộ Email & SĐT.
 */
@RestController
@RequestMapping(value = "/api/candidates", produces = MediaType.APPLICATION_JSON_VALUE)
public class CandidateApiController {

    private final PartnerCandidateSearchService candidateSearchService;

    public CandidateApiController(PartnerCandidateSearchService candidateSearchService) {
        this.candidateSearchService = candidateSearchService;
    }

    @GetMapping
    public CandidateApiPageResponseDto searchPublicCandidates(
            @RequestParam(value = "keyword", required = false, defaultValue = "") String keyword,
            @RequestParam(value = "location", required = false, defaultValue = "") String location,
            @RequestParam(value = "skillIds", required = false) List<Long> skillIds,
            @RequestParam(value = "minLevel", required = false, defaultValue = "1") Integer minLevel,
            @RequestParam(value = "sortBy", required = false, defaultValue = "updated") String sortBy,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "size", required = false, defaultValue = "6") int size) {

        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setKeyword(keyword);
        filter.setLocation(location);
        if (skillIds != null) {
            filter.setSkillIds(skillIds);
        }
        filter.setMinLevel(minLevel);
        filter.setSortBy(sortBy);
        filter.setPage(page);
        filter.setSize(size);

        Page<CandidateCardDto> resultPage = candidateSearchService.searchPublicCandidates(filter);
        List<CandidateApiItemDto> items = resultPage.getContent().stream()
                .map(CandidateApiItemDto::fromCard)
                .toList();

        Map<String, Object> appliedFilters = new LinkedHashMap<>();
        appliedFilters.put("keyword", filter.getKeyword());
        appliedFilters.put("location", filter.getLocation());
        appliedFilters.put("skillIds", filter.getSkillIds());
        appliedFilters.put("minLevel", filter.getMinLevel());
        appliedFilters.put("sortBy", filter.getSortBy());

        return new CandidateApiPageResponseDto(
                items,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages(),
                resultPage.isFirst(),
                resultPage.isLast(),
                appliedFilters);
    }
}
