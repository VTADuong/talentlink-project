package com.talentlink.talentlink.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * JPA Entity ánh xạ bảng interview_requests (Task T4E7AB4 & T4E7AB5):
 * Lưu đầy đủ vòng đời yêu cầu phỏng vấn:
 * - Đối tác gửi (PENDING) -> Admin chuyển cho sinh viên (FORWARDED)
 * - Sinh viên chấp nhận -> chốt lịch hẹn (ACCEPTED + scheduledAt) hoặc từ chối có lý do (DECLINED + studentResponseNote)
 * - Admin hủy khi cần (CANCELLED + adminNote).
 */
@Entity
@Table(
        name = "interview_requests",
        indexes = {
                @Index(name = "idx_interview_partner_created", columnList = "partner_user_id, created_at"),
                @Index(name = "idx_interview_profile_status", columnList = "profile_id, status"),
                @Index(name = "idx_interview_status_created", columnList = "status, created_at")
        }
)
public class InterviewRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "partner_user_id", nullable = false)
    private Long partnerUserId;

    @Column(name = "profile_id", nullable = false)
    private Long profileId;

    @Column(name = "company_name", length = 180)
    private String companyName;

    @Column(name = "position_title", nullable = false, length = 150)
    private String positionTitle;

    @Column(name = "interview_mode", nullable = false, length = 20)
    private String interviewMode;

    @Column(name = "proposed_time", nullable = false)
    private LocalDateTime proposedTime;

    @Column(name = "note", length = 1500)
    private String note;

    @Column(name = "status", nullable = false, length = 25)
    private String status = InterviewStatus.PENDING.name();

    @Column(name = "forwarded_by_admin_id")
    private Long forwardedByAdminId;

    @Column(name = "forwarded_by_admin_name", length = 120)
    private String forwardedByAdminName;

    @Column(name = "forwarded_at")
    private LocalDateTime forwardedAt;

    @Column(name = "admin_note", length = 1000)
    private String adminNote;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Column(name = "student_response_note", length = 1000)
    private String studentResponseNote;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(name = "cancelled_by_role", length = 20)
    private String cancelledByRole;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public InterviewRequest() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPartnerUserId() {
        return partnerUserId;
    }

    public void setPartnerUserId(Long partnerUserId) {
        this.partnerUserId = partnerUserId;
    }

    public Long getProfileId() {
        return profileId;
    }

    public void setProfileId(Long profileId) {
        this.profileId = profileId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public String getInterviewMode() {
        return interviewMode;
    }

    public void setInterviewMode(String interviewMode) {
        this.interviewMode = interviewMode;
    }

    public LocalDateTime getProposedTime() {
        return proposedTime;
    }

    public void setProposedTime(LocalDateTime proposedTime) {
        this.proposedTime = proposedTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getForwardedByAdminId() {
        return forwardedByAdminId;
    }

    public void setForwardedByAdminId(Long forwardedByAdminId) {
        this.forwardedByAdminId = forwardedByAdminId;
    }

    public String getForwardedByAdminName() {
        return forwardedByAdminName;
    }

    public void setForwardedByAdminName(String forwardedByAdminName) {
        this.forwardedByAdminName = forwardedByAdminName;
    }

    public LocalDateTime getForwardedAt() {
        return forwardedAt;
    }

    public void setForwardedAt(LocalDateTime forwardedAt) {
        this.forwardedAt = forwardedAt;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = adminNote;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public String getStudentResponseNote() {
        return studentResponseNote;
    }

    public void setStudentResponseNote(String studentResponseNote) {
        this.studentResponseNote = studentResponseNote;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }

    public String getCancelledByRole() {
        return cancelledByRole;
    }

    public void setCancelledByRole(String cancelledByRole) {
        this.cancelledByRole = cancelledByRole;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
