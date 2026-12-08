package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.AdminDashboardStatsDto;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ tổng hợp số liệu Dashboard thống kê cho Quản trị viên (/admin — Task T4E7AB7):
 * - Toàn bộ số liệu đều lấy trực tiếp bằng truy vấn gộp GROUP BY / COUNT dưới CSDL
 *   (tuyệt đối KHÔNG gọi findAll() tải hết bản ghi lên bộ nhớ).
 */
@Service
public class AdminDashboardService {

    public static final int TOP_SKILLS_LIMIT = 10;
    public static final int REGISTRATION_WINDOW_DAYS = 30;
    private static final DateTimeFormatter DAY_LABEL_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final ProfileRepository profileRepository;
    private final ProfileSkillRepository profileSkillRepository;
    private final InterviewRequestRepository interviewRequestRepository;
    private final UserRepository userRepository;

    public AdminDashboardService(
            ProfileRepository profileRepository,
            ProfileSkillRepository profileSkillRepository,
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.profileSkillRepository = profileSkillRepository;
        this.interviewRequestRepository = interviewRequestRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsDto getDashboardStats() {
        // 1. Số hồ sơ theo trạng thái (GROUP BY p.approvalStatus)
        Map<String, Long> profileCountMap = toStringCountMap(
                profileRepository.countProfilesGroupedByApprovalStatus());
        long draftProfiles = profileCountMap.getOrDefault(ProfileApprovalStatus.DRAFT.name(), 0L);
        long pendingProfiles = profileCountMap.getOrDefault(ProfileApprovalStatus.PENDING.name(), 0L);
        long approvedProfiles = profileCountMap.getOrDefault(ProfileApprovalStatus.APPROVED.name(), 0L);
        long rejectedProfiles = profileCountMap.getOrDefault(ProfileApprovalStatus.REJECTED.name(), 0L);
        long totalProfiles = draftProfiles + pendingProfiles + approvedProfiles + rejectedProfiles;

        List<String> profileStatusLabels = List.of("Riêng tư", "Chờ duyệt", "Công khai", "Bị từ chối");
        List<Long> profileStatusCounts = List.of(draftProfiles, pendingProfiles, approvedProfiles, rejectedProfiles);

        // 2. Top 10 kỹ năng phổ biến (GROUP BY s.id, s.name ORDER BY COUNT DESC LIMIT 10)
        List<Object[]> topSkillRows = profileSkillRepository.findTopPopularSkills(
                PageRequest.of(0, TOP_SKILLS_LIMIT));
        List<String> topSkillLabels = new ArrayList<>();
        List<Long> topSkillCounts = new ArrayList<>();
        if (topSkillRows != null) {
            for (Object[] row : topSkillRows) {
                if (row != null && row.length >= 2 && row[0] != null) {
                    topSkillLabels.add(row[0].toString());
                    topSkillCounts.add(toLong(row[1]));
                }
            }
        }

        // 3. Số yêu cầu phỏng vấn theo trạng thái (GROUP BY ir.status)
        Map<String, Long> interviewCountMap = toStringCountMap(
                interviewRequestRepository.countInterviewsGroupedByStatus());
        long interviewPending = interviewCountMap.getOrDefault(InterviewStatus.PENDING.name(), 0L);
        long interviewForwarded = interviewCountMap.getOrDefault(InterviewStatus.FORWARDED.name(), 0L);
        long interviewAccepted = interviewCountMap.getOrDefault(InterviewStatus.ACCEPTED.name(), 0L);
        long interviewDeclined = interviewCountMap.getOrDefault(InterviewStatus.DECLINED.name(), 0L);
        long interviewCancelled = interviewCountMap.getOrDefault(InterviewStatus.CANCELLED.name(), 0L);
        long interviewCompleted = interviewCountMap.getOrDefault(InterviewStatus.COMPLETED.name(), 0L);
        long totalInterviews = interviewPending + interviewForwarded + interviewAccepted
                + interviewDeclined + interviewCancelled + interviewCompleted;

        List<String> interviewStatusLabels = List.of(
                "Đã gửi", "Đã chuyển SV", "Đã chốt lịch", "Đã từ chối", "Đã hủy");
        List<Long> interviewStatusCounts = List.of(
                interviewPending, interviewForwarded, interviewAccepted + interviewCompleted,
                interviewDeclined, interviewCancelled);

        // 4. Số đăng ký mới 30 ngày gần nhất (GROUP BY ngày dưới CSDL + bù 0 cho ngày trống)
        LocalDate today = LocalDate.now();
        LocalDate startDay = today.minusDays(REGISTRATION_WINDOW_DAYS - 1L);
        LocalDateTime since = startDay.atStartOfDay();

        List<Object[]> registrationRows = userRepository.countNewRegistrationsByDaySince(since);
        Map<LocalDate, Long> regByDay = new HashMap<>();
        if (registrationRows != null) {
            for (Object[] row : registrationRows) {
                if (row != null && row.length >= 2 && row[0] != null) {
                    LocalDate day = toLocalDate(row[0]);
                    if (day != null) {
                        regByDay.merge(day, toLong(row[1]), Long::sum);
                    }
                }
            }
        }

        List<String> registrationDateLabels = new ArrayList<>(REGISTRATION_WINDOW_DAYS);
        List<Long> registrationDailyCounts = new ArrayList<>(REGISTRATION_WINDOW_DAYS);
        long newRegistrationsLast30Days = 0L;
        for (int i = 0; i < REGISTRATION_WINDOW_DAYS; i++) {
            LocalDate day = startDay.plusDays(i);
            long count = regByDay.getOrDefault(day, 0L);
            registrationDateLabels.add(day.format(DAY_LABEL_FMT));
            registrationDailyCounts.add(count);
            newRegistrationsLast30Days += count;
        }

        return new AdminDashboardStatsDto(
                totalProfiles,
                approvedProfiles,
                pendingProfiles,
                totalInterviews,
                interviewAccepted + interviewCompleted,
                newRegistrationsLast30Days,
                profileStatusLabels,
                profileStatusCounts,
                topSkillLabels,
                topSkillCounts,
                interviewStatusLabels,
                interviewStatusCounts,
                registrationDateLabels,
                registrationDailyCounts
        );
    }

    private Map<String, Long> toStringCountMap(List<Object[]> rows) {
        Map<String, Long> map = new HashMap<>();
        if (rows == null) {
            return map;
        }
        for (Object[] row : rows) {
            if (row != null && row.length >= 2 && row[0] != null) {
                String key = row[0].toString().trim().toUpperCase();
                map.merge(key, toLong(row[1]), Long::sum);
            }
        }
        return map;
    }

    private long toLong(Object val) {
        if (val instanceof Number n) {
            return n.longValue();
        }
        if (val != null) {
            try {
                return Long.parseLong(val.toString().trim());
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
        return 0L;
    }

    private LocalDate toLocalDate(Object val) {
        if (val instanceof LocalDate ld) {
            return ld;
        }
        if (val instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (val instanceof LocalDateTime ldt) {
            return ldt.toLocalDate();
        }
        try {
            String raw = val.toString().trim();
            return LocalDate.parse(raw.length() >= 10 ? raw.substring(0, 10) : raw);
        } catch (Exception ignored) {
            return null;
        }
    }
}
