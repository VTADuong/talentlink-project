package com.talentlink.talentlink.dto;

import java.util.List;
import java.util.Map;

/**
 * DTO phản hồi JSON có phân trang cho REST API GET /api/candidates (Task T4E7AC1).
 */
public class CandidateApiPageResponseDto {

    private final List<CandidateApiItemDto> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final boolean first;
    private final boolean last;
    private final Map<String, Object> appliedFilters;

    public CandidateApiPageResponseDto(
            List<CandidateApiItemDto> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            Map<String, Object> appliedFilters) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.first = first;
        this.last = last;
        this.appliedFilters = appliedFilters;
    }

    public List<CandidateApiItemDto> getContent() {
        return content;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean isFirst() {
        return first;
    }

    public boolean isLast() {
        return last;
    }

    public Map<String, Object> getAppliedFilters() {
        return appliedFilters;
    }
}
