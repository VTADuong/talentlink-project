package com.talentlink.talentlink.entity;

import java.util.List;

/**
 * Trạng thái của Yêu cầu phỏng vấn (Task T4E7AB4):
 * - PENDING  : Đang chờ ứng viên phản hồi (đang xử lý).
 * - ACCEPTED : Ứng viên đã chấp nhận lời mời phỏng vấn (đang xử lý).
 * - DECLINED : Ứng viên đã từ chối.
 * - CANCELLED: Đối tác đã hủy yêu cầu.
 * - COMPLETED: Đã hoàn thành phỏng vấn.
 */
public enum InterviewStatus {
    PENDING("Chờ phản hồi", "bg-warning text-dark"),
    ACCEPTED("Đã chấp nhận", "bg-success"),
    DECLINED("Đã từ chối", "bg-danger"),
    CANCELLED("Đã hủy", "bg-secondary"),
    COMPLETED("Đã hoàn thành", "bg-info text-dark");

    /**
     * Các trạng thái được coi là "đang xử lý" — không cho gửi yêu cầu mới trùng ứng viên.
     */
    public static final List<String> ACTIVE_STATUS_CODES = List.of(
            PENDING.name(),
            ACCEPTED.name()
    );

    private final String label;
    private final String badgeClass;

    InterviewStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isActiveInProgress() {
        return this == PENDING || this == ACCEPTED;
    }

    public static InterviewStatus fromCode(String code) {
        if (code == null || code.isBlank()) {
            return PENDING;
        }
        for (InterviewStatus status : values()) {
            if (status.name().equalsIgnoreCase(code.trim())) {
                return status;
            }
        }
        return PENDING;
    }
}
