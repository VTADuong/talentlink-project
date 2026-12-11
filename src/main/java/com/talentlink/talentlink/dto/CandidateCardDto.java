package com.talentlink.talentlink.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO hiển thị từng thẻ Ứng viên Công khai trong trang /partner/candidates (Task T4E7AB1).
 * Tuyệt đối không chứa Email hay Số điện thoại của sinh viên.
 */
public class CandidateCardDto {

    private final Long profileId;
    private final String fullName;
    private final String avatarUrl;
    private final String avatarInitial;
    private final String desiredPosition;
    private final String desiredLocation;
    private final String bioSnippet;
    private final int completenessScore;
    private final LocalDateTime updatedAt;
    private final List<StudentSkillViewDto> skills;

    public CandidateCardDto(
            Long profileId,
            String fullName,
            String avatarUrl,
            String avatarInitial,
            String desiredPosition,
            String desiredLocation,
            String bioSnippet,
            int completenessScore,
            LocalDateTime updatedAt,
            List<StudentSkillViewDto> skills) {
        this.profileId = profileId;
        this.fullName = fullName;
        this.avatarUrl = avatarUrl;
        this.avatarInitial = avatarInitial;
        this.desiredPosition = desiredPosition;
        this.desiredLocation = desiredLocation;
        this.bioSnippet = bioSnippet;
        this.completenessScore = completenessScore;
        this.updatedAt = updatedAt;
        this.skills = skills;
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

    public String getAvatarInitial() {
        return avatarInitial;
    }

    public String getDesiredPosition() {
        return desiredPosition;
    }

    public String getDesiredLocation() {
        return desiredLocation;
    }

    public String getBioSnippet() {
        return bioSnippet;
    }

    public int getCompletenessScore() {
        return completenessScore;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<StudentSkillViewDto> getSkills() {
        return skills;
    }
}
