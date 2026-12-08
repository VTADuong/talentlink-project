package com.talentlink.talentlink.entity;

import java.util.Locale;

/**
 * Các trạng thái chuẩn trong luồng duyệt hồ sơ sinh viên (Task T4E7AAE):
 * Riêng tư (DRAFT) → Chờ duyệt (PENDING) → Công khai (APPROVED) / Bị từ chối (REJECTED).
 */
public enum ProfileApprovalStatus {

    DRAFT("Riêng tư"),
    PENDING("Chờ duyệt"),
    APPROVED("Công khai"),
    REJECTED("Bị từ chối");

    private final String vietnameseLabel;

    ProfileApprovalStatus(String vietnameseLabel) {
        this.vietnameseLabel = vietnameseLabel;
    }

    public String getVietnameseLabel() {
        return vietnameseLabel;
    }

    public static ProfileApprovalStatus fromCode(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return DRAFT;
        }
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
        if ("PRIVATE".equals(normalized)) {
            return DRAFT;
        }
        if ("PUBLIC".equals(normalized)) {
            return APPROVED;
        }
        return switch (normalized) {
            case "DRAFT" -> DRAFT;
            case "PENDING" -> PENDING;
            case "APPROVED" -> APPROVED;
            case "REJECTED" -> REJECTED;
            default -> throw new IllegalArgumentException("Trạng thái hồ sơ không hợp lệ: " + rawStatus);
        };
    }

    /**
     * Kiểm tra quy tắc chuyển trạng thái hợp lệ (chặn chuyển sai thứ tự):
     * - DRAFT (Riêng tư)    → chỉ được sang PENDING (Chờ duyệt).
     * - PENDING (Chờ duyệt) → được sang APPROVED (Công khai), REJECTED (Bị từ chối), hoặc DRAFT (Rút về Riêng tư).
     * - APPROVED (Công khai)→ chỉ được sang DRAFT (Rút về Riêng tư).
     * - REJECTED (Bị từ chối)→ được sang PENDING (Sửa xong gửi lại) hoặc DRAFT (Rút về Riêng tư).
     */
    public boolean canTransitionTo(ProfileApprovalStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case DRAFT -> target == PENDING;
            case PENDING -> target == APPROVED || target == REJECTED || target == DRAFT;
            case APPROVED -> target == DRAFT;
            case REJECTED -> target == PENDING || target == DRAFT;
        };
    }
}
