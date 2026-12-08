package com.talentlink.talentlink.dto;

import java.time.LocalDateTime;

/**
 * DTO hiển thị từng yêu cầu phỏng vấn trong danh sách yêu cầu của Đối tác (/partner/interviews — Task T4E7AB4 & T4E7AB5).
 */
public class PartnerInterviewViewDto {

    private final Long requestId;
    private final Long profileId;
    private final String candidateFullName;
    private final String candidateAvatarUrl;
    private final String candidateAvatarInitial;
    private final String candidateHeadline;
    private final boolean publicProfile;
    private final String positionTitle;
    private final String interviewMode;
    private final String interviewModeLabel;
    private final LocalDateTime proposedTime;
    private final LocalDateTime scheduledAt;
    private final String note;
    private final String adminNote;
    private final String status;
    private final String statusLabel;
    private final String statusBadgeClass;
    private final String studentResponseNote;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public PartnerInterviewViewDto(
            Long requestId,
            Long profileId,
            String candidateFullName,
            String candidateAvatarUrl,
            String candidateAvatarInitial,
            String candidateHeadline,
            boolean publicProfile,
            String positionTitle,
            String interviewMode,
            String interviewModeLabel,
            LocalDateTime proposedTime,
            String note,
            String status,
            String statusLabel,
            String statusBadgeClass,
            String studentResponseNote,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this(requestId, profileId, candidateFullName, candidateAvatarUrl, candidateAvatarInitial,
                candidateHeadline, publicProfile, positionTitle, interviewMode, interviewModeLabel,
                proposedTime, null, note, null, status, statusLabel, statusBadgeClass,
                studentResponseNote, createdAt, updatedAt);
    }

    public PartnerInterviewViewDto(
            Long requestId,
            Long profileId,
            String candidateFullName,
            String candidateAvatarUrl,
            String candidateAvatarInitial,
            String candidateHeadline,
            boolean publicProfile,
            String positionTitle,
            String interviewMode,
            String interviewModeLabel,
            LocalDateTime proposedTime,
            LocalDateTime scheduledAt,
            String note,
            String adminNote,
            String status,
            String statusLabel,
            String statusBadgeClass,
            String studentResponseNote,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.requestId = requestId;
        this.profileId = profileId;
        this.candidateFullName = candidateFullName;
        this.candidateAvatarUrl = candidateAvatarUrl;
        this.candidateAvatarInitial = candidateAvatarInitial;
        this.candidateHeadline = candidateHeadline;
        this.publicProfile = publicProfile;
        this.positionTitle = positionTitle;
        this.interviewMode = interviewMode;
        this.interviewModeLabel = interviewModeLabel;
        this.proposedTime = proposedTime;
        this.scheduledAt = scheduledAt;
        this.note = note;
        this.adminNote = adminNote;
        this.status = status;
        this.statusLabel = statusLabel;
        this.statusBadgeClass = statusBadgeClass;
        this.studentResponseNote = studentResponseNote;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getRequestId() {
        return requestId;
    }

    public Long getProfileId() {
        return profileId;
    }

    public String getCandidateFullName() {
        return candidateFullName;
    }

    public String getCandidateAvatarUrl() {
        return candidateAvatarUrl;
    }

    public String getCandidateAvatarInitial() {
        return candidateAvatarInitial;
    }

    public String getCandidateHeadline() {
        return candidateHeadline;
    }

    public boolean isPublicProfile() {
        return publicProfile;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public String getInterviewMode() {
        return interviewMode;
    }

    public String getInterviewModeLabel() {
        return interviewModeLabel;
    }

    public LocalDateTime getProposedTime() {
        return proposedTime;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public String getNote() {
        return note;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public String getStatus() {
        return status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public String getStatusBadgeClass() {
        return statusBadgeClass;
    }

    public String getStudentResponseNote() {
        return studentResponseNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
