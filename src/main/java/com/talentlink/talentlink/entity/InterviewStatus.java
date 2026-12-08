package com.talentlink.talentlink.entity;

import java.util.List;

/**
 * Trạng thái xử lý Yêu cầu phỏng vấn (Task T4E7AB4 & T4E7AB5):
 * Luồng chuẩn:
 *   PENDING (Đã gửi) -> FORWARDED (Admin đã chuyển cho sinh viên) -> ACCEPTED (Chấp nhận & chốt lịch hẹn) / DECLINED (Từ chối có lý do)
 *   Admin có thể hủy (CANCELLED) khi cần ở các trạng thái đang xử lý (PENDING / FORWARDED / ACCEPTED).
 */
public enum InterviewStatus {
    PENDING("Đã gửi (Chờ chuyển)", "bg-warning text-dark"),
    FORWARDED("Đã chuyển cho sinh viên", "bg-primary"),
    ACCEPTED("Đã chấp nhận (Chốt lịch hẹn)", "bg-success"),
    DECLINED("Đã từ chối", "bg-danger"),
    CANCELLED("Đã hủy", "bg-secondary"),
    COMPLETED("Đã hoàn thành", "bg-info text-dark");

    /**
     * Các trạng thái đang xử lý — không cho Đối tác gửi thêm yêu cầu trùng ứng viên.
     */
    public static final List<String> ACTIVE_STATUS_CODES = List.of(
            PENDING.name(),
            FORWARDED.name(),
            ACCEPTED.name()
    );

    /**
     * Các trạng thái hiển thị với Sinh viên (chỉ những yêu cầu Admin đã chuyển trở đi).
     */
    public static final List<String> STUDENT_VISIBLE_STATUS_CODES = List.of(
            FORWARDED.name(),
            ACCEPTED.name(),
            DECLINED.name(),
            CANCELLED.name(),
            COMPLETED.name()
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
        return this == PENDING || this == FORWARDED || this == ACCEPTED;
    }

    public boolean canAdminForward() {
        return this == PENDING;
    }

    public boolean canStudentRespond() {
        return this == FORWARDED;
    }

    public boolean canAdminCancel() {
        return this == PENDING || this == FORWARDED || this == ACCEPTED;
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
