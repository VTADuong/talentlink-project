package com.talentlink.talentlink.entity;

/**
 * Hình thức phỏng vấn (Task T4E7AB4): Online hoặc Offline.
 */
public enum InterviewMode {
    ONLINE("Trực tuyến (Online)"),
    OFFLINE("Trực tiếp tại văn phòng (Offline)");

    private final String label;

    InterviewMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static InterviewMode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (InterviewMode mode : values()) {
            if (mode.name().equalsIgnoreCase(code.trim())) {
                return mode;
            }
        }
        return null;
    }
}
