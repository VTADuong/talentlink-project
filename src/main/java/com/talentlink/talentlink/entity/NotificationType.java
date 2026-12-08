package com.talentlink.talentlink.entity;

/**
 * Phân loại Thông báo trong hệ thống TalentLink (Task T4E7AB6).
 */
public enum NotificationType {
    PROFILE_APPROVED("Hồ sơ được duyệt", "bi-patch-check-fill text-success"),
    PROFILE_REJECTED("Hồ sơ bị từ chối", "bi-x-octagon-fill text-danger"),
    INTERVIEW_NEW("Yêu cầu phỏng vấn mới", "bi-calendar-plus-fill text-primary"),
    INTERVIEW_FORWARDED("Lời mời phỏng vấn mới", "bi-envelope-paper-fill text-info"),
    INTERVIEW_ACCEPTED("Ứng viên chấp nhận phỏng vấn", "bi-calendar-check-fill text-success"),
    INTERVIEW_DECLINED("Ứng viên từ chối phỏng vấn", "bi-calendar-x-fill text-danger"),
    INTERVIEW_CANCELLED("Yêu cầu phỏng vấn đã hủy", "bi-slash-circle-fill text-secondary");

    private final String label;
    private final String iconClass;

    NotificationType(String label, String iconClass) {
        this.label = label;
        this.iconClass = iconClass;
    }

    public String getLabel() {
        return label;
    }

    public String getIconClass() {
        return iconClass;
    }

    public static NotificationType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return INTERVIEW_NEW;
        }
        for (NotificationType type : values()) {
            if (type.name().equalsIgnoreCase(code.trim())) {
                return type;
            }
        }
        return INTERVIEW_NEW;
    }
}
