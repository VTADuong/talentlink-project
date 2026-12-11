package com.talentlink.talentlink.dto;

import java.time.LocalDateTime;

/**
 * DTO hiển thị chi tiết Yêu cầu phỏng vấn cho Quản trị viên (/admin/interviews)
 * và Sinh viên (/me/interviews) — Task T4E7AB5.
 */
public class InterviewWorkflowViewDto {

    private final Long requestId;
    private final Long profileId;
    private final String companyName;
    private final String partnerName;
    private final String candidateFullName;
    private final String candidateAvatarUrl;
    private final String candidateAvatarInitial;
    private final String candidateHeadline;
    private final String positionTitle;
    private final String interviewMode;
    private final String interviewModeLabel;
    private final LocalDateTime proposedTime;
    private final LocalDateTime scheduledAt;
    private final String note;
    private final String adminNote;
    private final String studentResponseNote;
    private final String status;
    private final String statusLabel;
    private final String statusBadgeClass;
    private final String forwardedByAdminName;
    private final LocalDateTime forwardedAt;
    private final LocalDateTime respondedAt;
    private final String cancelledByRole;
    private final LocalDateTime createdAt;

    public InterviewWorkflowViewDto(
            Long requestId,
            Long profileId,
            String companyName,
            String partnerName,
            String candidateFullName,
            String candidateAvatarUrl,
            String candidateAvatarInitial,
            String candidateHeadline,
            String positionTitle,
            String interviewMode,
            String interviewModeLabel,
            LocalDateTime proposedTime,
            LocalDateTime scheduledAt,
            String note,
            String adminNote,
            String studentResponseNote,
            String status,
            String statusLabel,
            String statusBadgeClass,
            String forwardedByAdminName,
            LocalDateTime forwardedAt,
            LocalDateTime respondedAt,
            String cancelledByRole,
            LocalDateTime createdAt) {
        this.requestId = requestId;
        this.profileId = profileId;
        this.companyName = companyName;
        this.partnerName = partnerName;
        this.candidateFullName = candidateFullName;
        this.candidateAvatarUrl = candidateAvatarUrl;
        this.candidateAvatarInitial = candidateAvatarInitial;
        this.candidateHeadline = candidateHeadline;
        this.positionTitle = positionTitle;
        this.interviewMode = interviewMode;
        this.interviewModeLabel = interviewModeLabel;
        this.proposedTime = proposedTime;
        this.scheduledAt = scheduledAt;
        this.note = note;
        this.adminNote = adminNote;
        this.studentResponseNote = studentResponseNote;
        this.status = status;
        this.statusLabel = statusLabel;
        this.statusBadgeClass = statusBadgeClass;
        this.forwardedByAdminName = forwardedByAdminName;
        this.forwardedAt = forwardedAt;
        this.respondedAt = respondedAt;
        this.cancelledByRole = cancelledByRole;
        this.createdAt = createdAt;
    }

    public Long getRequestId() {
        return requestId;
    }

    public Long getProfileId() {
        return profileId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getPartnerName() {
        return partnerName;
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

    public String getStudentResponseNote() {
        return studentResponseNote;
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

    public String getForwardedByAdminName() {
        return forwardedByAdminName;
    }

    public LocalDateTime getForwardedAt() {
        return forwardedAt;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public String getCancelledByRole() {
        return cancelledByRole;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
