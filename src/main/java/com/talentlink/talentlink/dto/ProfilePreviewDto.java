package com.talentlink.talentlink.dto;

import com.talentlink.talentlink.entity.Certificate;
import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.Project;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * DTO cho Trang xem trước hồ sơ đúng như Đối tác sẽ thấy (Task T4E7AAC):
 * - Chứa đầy đủ: Thông tin cơ bản, Học vấn, Kỹ năng theo nhóm, Dự án cá nhân, Chứng chỉ.
 * - Tuyệt đối KHÔNG chứa trường email và số điện thoại (ẩn thông tin liên hệ nhạy cảm khỏi góc nhìn Đối tác).
 */
public class ProfilePreviewDto {

    private final Long profileId;
    private final String fullName;
    private final String avatarUrl;
    private final String avatarInitial;
    private final LocalDate dateOfBirth;
    private final String desiredPosition;
    private final String desiredLocation;
    private final String bio;
    private final Integer yearsOfExperience;
    private final String visibility;
    private final boolean openToWork;
    private final String approvalStatus;
    private final List<Education> educations;
    private final Map<String, List<StudentSkillViewDto>> groupedSkills;
    private final List<Project> projects;
    private final List<Certificate> certificates;

    public ProfilePreviewDto(
            Long profileId,
            String fullName,
            String avatarUrl,
            String avatarInitial,
            LocalDate dateOfBirth,
            String desiredPosition,
            String desiredLocation,
            String bio,
            Integer yearsOfExperience,
            String visibility,
            boolean openToWork,
            String approvalStatus,
            List<Education> educations,
            Map<String, List<StudentSkillViewDto>> groupedSkills,
            List<Project> projects,
            List<Certificate> certificates) {
        this.profileId = profileId;
        this.fullName = fullName;
        this.avatarUrl = avatarUrl;
        this.avatarInitial = avatarInitial;
        this.dateOfBirth = dateOfBirth;
        this.desiredPosition = desiredPosition;
        this.desiredLocation = desiredLocation;
        this.bio = bio;
        this.yearsOfExperience = yearsOfExperience;
        this.visibility = visibility;
        this.openToWork = openToWork;
        this.approvalStatus = approvalStatus;
        this.educations = educations;
        this.groupedSkills = groupedSkills;
        this.projects = projects;
        this.certificates = certificates;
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

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getDesiredPosition() {
        return desiredPosition;
    }

    public String getDesiredLocation() {
        return desiredLocation;
    }

    public String getBio() {
        return bio;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getVisibility() {
        return visibility;
    }

    public boolean isOpenToWork() {
        return openToWork;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public List<Education> getEducations() {
        return educations;
    }

    public Map<String, List<StudentSkillViewDto>> getGroupedSkills() {
        return groupedSkills;
    }

    public List<Project> getProjects() {
        return projects;
    }

    public List<Certificate> getCertificates() {
        return certificates;
    }

    public int getTotalSkillsCount() {
        return groupedSkills == null ? 0 : groupedSkills.values().stream().mapToInt(List::size).sum();
    }
}
