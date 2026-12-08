package com.talentlink.talentlink.dto;

import java.util.List;

/**
 * DTO chứa toàn bộ số liệu tổng hợp cho Dashboard thống kê Quản trị viên (/admin — Task T4E7AB7):
 * - Số hồ sơ theo trạng thái (DRAFT, PENDING, APPROVED, REJECTED).
 * - Top 10 kỹ năng phổ biến nhất.
 * - Số yêu cầu phỏng vấn theo trạng thái (PENDING, FORWARDED, ACCEPTED, DECLINED, CANCELLED).
 * - Số đăng ký mới 30 ngày gần nhất theo từng ngày.
 */
public class AdminDashboardStatsDto {

    private final long totalProfiles;
    private final long publicProfiles;
    private final long pendingProfiles;
    private final long totalInterviews;
    private final long acceptedInterviews;
    private final long newRegistrationsLast30Days;

    private final List<String> profileStatusLabels;
    private final List<Long> profileStatusCounts;

    private final List<String> topSkillLabels;
    private final List<Long> topSkillCounts;

    private final List<String> interviewStatusLabels;
    private final List<Long> interviewStatusCounts;

    private final List<String> registrationDateLabels;
    private final List<Long> registrationDailyCounts;

    public AdminDashboardStatsDto(
            long totalProfiles,
            long publicProfiles,
            long pendingProfiles,
            long totalInterviews,
            long acceptedInterviews,
            long newRegistrationsLast30Days,
            List<String> profileStatusLabels,
            List<Long> profileStatusCounts,
            List<String> topSkillLabels,
            List<Long> topSkillCounts,
            List<String> interviewStatusLabels,
            List<Long> interviewStatusCounts,
            List<String> registrationDateLabels,
            List<Long> registrationDailyCounts) {
        this.totalProfiles = totalProfiles;
        this.publicProfiles = publicProfiles;
        this.pendingProfiles = pendingProfiles;
        this.totalInterviews = totalInterviews;
        this.acceptedInterviews = acceptedInterviews;
        this.newRegistrationsLast30Days = newRegistrationsLast30Days;
        this.profileStatusLabels = profileStatusLabels;
        this.profileStatusCounts = profileStatusCounts;
        this.topSkillLabels = topSkillLabels;
        this.topSkillCounts = topSkillCounts;
        this.interviewStatusLabels = interviewStatusLabels;
        this.interviewStatusCounts = interviewStatusCounts;
        this.registrationDateLabels = registrationDateLabels;
        this.registrationDailyCounts = registrationDailyCounts;
    }

    public static AdminDashboardStatsDto empty() {
        return new AdminDashboardStatsDto(
                0, 0, 0, 0, 0, 0,
                List.of("Riêng tư", "Chờ duyệt", "Công khai", "Bị từ chối"),
                List.of(0L, 0L, 0L, 0L),
                List.of(),
                List.of(),
                List.of("Đã gửi", "Đã chuyển SV", "Đã chốt lịch", "Đã từ chối", "Đã hủy"),
                List.of(0L, 0L, 0L, 0L, 0L),
                List.of(),
                List.of()
        );
    }

    public long getTotalProfiles() {
        return totalProfiles;
    }

    public long getPublicProfiles() {
        return publicProfiles;
    }

    public long getPendingProfiles() {
        return pendingProfiles;
    }

    public long getTotalInterviews() {
        return totalInterviews;
    }

    public long getAcceptedInterviews() {
        return acceptedInterviews;
    }

    public long getNewRegistrationsLast30Days() {
        return newRegistrationsLast30Days;
    }

    public List<String> getProfileStatusLabels() {
        return profileStatusLabels;
    }

    public List<Long> getProfileStatusCounts() {
        return profileStatusCounts;
    }

    public List<String> getTopSkillLabels() {
        return topSkillLabels;
    }

    public List<Long> getTopSkillCounts() {
        return topSkillCounts;
    }

    public List<String> getInterviewStatusLabels() {
        return interviewStatusLabels;
    }

    public List<Long> getInterviewStatusCounts() {
        return interviewStatusCounts;
    }

    public List<String> getRegistrationDateLabels() {
        return registrationDateLabels;
    }

    public List<Long> getRegistrationDailyCounts() {
        return registrationDailyCounts;
    }
}
