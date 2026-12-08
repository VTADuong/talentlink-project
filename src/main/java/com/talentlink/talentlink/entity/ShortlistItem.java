package com.talentlink.talentlink.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * JPA Entity ánh xạ bảng shortlists (Task T4E7AB3 — Shortlist ứng viên của Đối tác):
 * - Ràng buộc duy nhất (partner_user_id, profile_id) đảm bảo KHÔNG thêm trùng ứng viên.
 * - Lưu ghi chú riêng (private_note) chỉ Đối tác sở hữu mới thấy.
 */
@Entity
@Table(
        name = "shortlists",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_shortlist_partner_profile",
                        columnNames = {"partner_user_id", "profile_id"}
                )
        },
        indexes = {
                @Index(name = "idx_shortlist_partner_created", columnList = "partner_user_id, created_at")
        }
)
public class ShortlistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "partner_user_id", nullable = false)
    private Long partnerUserId;

    @Column(name = "profile_id", nullable = false)
    private Long profileId;

    @Column(name = "private_note", length = 1000)
    private String privateNote;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ShortlistItem() {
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

    public String getPrivateNote() {
        return privateNote;
    }

    public void setPrivateNote(String privateNote) {
        this.privateNote = privateNote;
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
