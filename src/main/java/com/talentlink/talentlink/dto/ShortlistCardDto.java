package com.talentlink.talentlink.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO hiển thị từng ứng viên trong trang Shortlist của tôi (/partner/shortlist — Task T4E7AB3).
 * Chứa thông tin hồ sơ ứng viên (ẩn Email & SĐT) kèm ghi chú riêng của Đối tác.
 */
public class ShortlistCardDto {

    private final Long shortlistId;
    private final Long profileId;
    private final String fullName;
    private final String avatarUrl;
    private final String avatarInitial;
    private final String desiredPosition;
    private final String desiredLocation;
    private final int completenessScore;
    private final boolean publicProfile;
    private final String privateNote;
    private final LocalDateTime shortlistedAt;
    private final LocalDateTime updatedAt;
    private final List<StudentSkillViewDto> skills;

    public ShortlistCardDto(
            Long shortlistId,
            Long profileId,
            String fullName,
            String avatarUrl,
            String avatarInitial,
            String desiredPosition,
            String desiredLocation,
            int completenessScore,
            boolean publicProfile,
            String privateNote,
            LocalDateTime shortlistedAt,
            LocalDateTime updatedAt,
            List<StudentSkillViewDto> skills) {
        this.shortlistId = shortlistId;
        this.profileId = profileId;
        this.fullName = fullName;
        this.avatarUrl = avatarUrl;
        this.avatarInitial = avatarInitial;
        this.desiredPosition = desiredPosition;
        this.desiredLocation = desiredLocation;
        this.completenessScore = completenessScore;
        this.publicProfile = publicProfile;
        this.privateNote = privateNote;
        this.shortlistedAt = shortlistedAt;
        this.updatedAt = updatedAt;
        this.skills = skills;
    }

    public Long getShortlistId() {
        return shortlistId;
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

    public int getCompletenessScore() {
        return completenessScore;
    }

    public boolean isPublicProfile() {
        return publicProfile;
    }

    public String getPrivateNote() {
        return privateNote;
    }

    public LocalDateTime getShortlistedAt() {
        return shortlistedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<StudentSkillViewDto> getSkills() {
        return skills;
    }
}
