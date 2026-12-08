package com.talentlink.talentlink.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO giữ toàn bộ điều kiện lọc tìm kiếm ứng viên trên URL (GET /partner/candidates — Task T4E7AB1):
 * - Từ khóa (họ tên, vị trí mong muốn)
 * - Nơi làm việc mong muốn
 * - Một hoặc nhiều kỹ năng (skillIds) kèm mức thành thạo tối thiểu (minLevel: 1–5)
 * - Sắp xếp theo mức hoàn thiện (completeness) hoặc mới cập nhật (updated)
 * - Phân trang (page, size)
 */
public class CandidateSearchFilterDto {

    private String keyword = "";
    private String location = "";
    private List<Long> skillIds = new ArrayList<>();
    private Integer minLevel = 1;
    private String sortBy = "updated";
    private int page = 0;
    private int size = 6;

    public CandidateSearchFilterDto() {
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword != null ? keyword : "";
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location != null ? location : "";
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds != null ? skillIds : new ArrayList<>();
    }

    public Integer getMinLevel() {
        return minLevel != null ? minLevel : 1;
    }

    public void setMinLevel(Integer minLevel) {
        this.minLevel = minLevel != null ? Math.max(1, Math.min(5, minLevel)) : 1;
    }

    public String getSortBy() {
        return sortBy != null ? sortBy : "updated";
    }

    public void setSortBy(String sortBy) {
        this.sortBy = (sortBy != null && !sortBy.isBlank()) ? sortBy.trim() : "updated";
    }

    public int getPage() {
        return Math.max(0, page);
    }

    public void setPage(int page) {
        this.page = Math.max(0, page);
    }

    public int getSize() {
        return Math.max(1, Math.min(24, size));
    }

    public void setSize(int size) {
        this.size = Math.max(1, Math.min(24, size));
    }

    public boolean hasSkillSelected(Long skillId) {
        return skillId != null && skillIds != null && skillIds.contains(skillId);
    }

    public boolean hasAnyFilter() {
        return (keyword != null && !keyword.isBlank())
                || (location != null && !location.isBlank())
                || (skillIds != null && !skillIds.isEmpty())
                || (minLevel != null && minLevel > 1);
    }
}
