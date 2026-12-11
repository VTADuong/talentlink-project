package com.talentlink.talentlink.dto;

import java.util.List;

/**
 * DTO biểu diễn Mức hoàn thiện hồ sơ sinh viên theo trọng số (Task T4E7AAD):
 * - Phần trăm tổng (0 - 100%).
 * - Nhãn trạng thái & màu thanh tiến độ.
 * - Danh sách các phần còn thiếu kèm anchorId để bấm vào nhảy thẳng tới đúng khối cần bổ sung trên /me/profile.
 */
public class ProfileCompletenessDto {

    public static class MissingSectionItem {
        private final String sectionName;
        private final String detail;
        private final int missingWeight;
        private final String anchorId;

        public MissingSectionItem(String sectionName, String detail, int missingWeight, String anchorId) {
            this.sectionName = sectionName;
            this.detail = detail;
            this.missingWeight = missingWeight;
            this.anchorId = anchorId;
        }

        public String getSectionName() {
            return sectionName;
        }

        public String getDetail() {
            return detail;
        }

        public int getMissingWeight() {
            return missingWeight;
        }

        public String getAnchorId() {
            return anchorId;
        }
    }

    private final int percentage;
    private final String statusLabel;
    private final String progressBarClass;
    private final int completedSections;
    private final int totalSections;
    private final List<MissingSectionItem> missingItems;

    public ProfileCompletenessDto(
            int percentage,
            String statusLabel,
            String progressBarClass,
            int completedSections,
            int totalSections,
            List<MissingSectionItem> missingItems) {
        this.percentage = percentage;
        this.statusLabel = statusLabel;
        this.progressBarClass = progressBarClass;
        this.completedSections = completedSections;
        this.totalSections = totalSections;
        this.missingItems = missingItems;
    }

    public int getPercentage() {
        return percentage;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public String getProgressBarClass() {
        return progressBarClass;
    }

    public int getCompletedSections() {
        return completedSections;
    }

    public int getTotalSections() {
        return totalSections;
    }

    public List<MissingSectionItem> getMissingItems() {
        return missingItems;
    }

    public boolean isFullyCompleted() {
        return percentage >= 100 && (missingItems == null || missingItems.isEmpty());
    }
}
