package com.talentlink.talentlink.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO JSON trả về cho từng ứng viên Công khai trong REST API GET /api/candidates (Task T4E7AC1).
 * Tuyệt đối không chứa Email hay Số điện thoại của sinh viên để đảm bảo quyền riêng tư.
 */
public class CandidateApiItemDto {

    private final Long profileId;
    private final String fullName;
    private final String avatarUrl;
    private final String headline;
    private final String location;
    private final String shortBio;
    private final Integer completenessScore;
    private final LocalDateTime updatedAt;
    private final List<SkillBadgeDto> skills;

    public CandidateApiItemDto(
            Long profileId,
            String fullName,
            String avatarUrl,
            String headline,
            String location,
            String shortBio,
            Integer completenessScore,
            LocalDateTime updatedAt,
            List<SkillBadgeDto> skills) {
        this.profileId = profileId;
        this.fullName = fullName;
        this.avatarUrl = avatarUrl;
        this.headline = headline;
        this.location = location;
        this.shortBio = shortBio;
        this.completenessScore = completenessScore;
        this.updatedAt = updatedAt;
        this.skills = skills;
    }

    public static CandidateApiItemDto fromCard(CandidateCardDto card) {
        List<SkillBadgeDto> skillDtos = card.getSkills() == null
                ? List.of()
                : card.getSkills().stream()
                        .map(s -> new SkillBadgeDto(
                                s.getSkillId(),
                                s.getSkillName(),
                                s.getCategory(),
                                s.getProficiencyLevel(),
                                s.getLevelTitle()))
                        .toList();
        return new CandidateApiItemDto(
                card.getProfileId(),
                card.getFullName(),
                card.getAvatarUrl(),
                card.getDesiredPosition(),
                card.getDesiredLocation(),
                card.getBioSnippet(),
                card.getCompletenessScore(),
                card.getUpdatedAt(),
                skillDtos);
    }

    public Long getProfileId() {
        return profileId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getHeadline() {
        return headline;
    }

    public String getLocation() {
        return location;
    }

    public String getShortBio() {
        return shortBio;
    }

    public Integer getCompletenessScore() {
        return completenessScore;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<SkillBadgeDto> getSkills() {
        return skills;
    }

    public static class SkillBadgeDto {
        private final Long skillId;
        private final String name;
        private final String category;
        private final Integer proficiencyLevel;
        private final String levelTitle;

        public SkillBadgeDto(
                Long skillId,
                String name,
                String category,
                Integer proficiencyLevel,
                String levelTitle) {
            this.skillId = skillId;
            this.name = name;
            this.category = category;
            this.proficiencyLevel = proficiencyLevel;
            this.levelTitle = levelTitle;
        }

        public Long getSkillId() {
            return skillId;
        }

        public String getName() {
            return name;
        }

        public String getCategory() {
            return category;
        }

        public Integer getProficiencyLevel() {
            return proficiencyLevel;
        }

        public String getLevelTitle() {
            return levelTitle;
        }
    }
}
