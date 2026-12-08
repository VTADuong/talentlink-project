package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.AdminDashboardStatsDto;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

/**
 * Unit test cho AdminDashboardService (Task T4E7AB7 — Dashboard thống kê Quản trị viên):
 * Đảm bảo toàn bộ 4 nhóm số liệu được lấy bằng truy vấn gộp GROUP BY, KHÔNG gọi findAll().
 */
@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private ProfileSkillRepository profileSkillRepository;

    @Mock
    private InterviewRequestRepository interviewRequestRepository;

    @Mock
    private UserRepository userRepository;

    private AdminDashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new AdminDashboardService(
                profileRepository,
                profileSkillRepository,
                interviewRequestRepository,
                userRepository);
    }

    @Test
    @DisplayName("T4E7AB7-1: Thống kê hồ sơ theo trạng thái bằng truy vấn gộp GROUP BY (không tải hết bản ghi)")
    void getDashboardStats_AggregatesProfileStatusesWithoutFindAll() {
        when(profileRepository.countProfilesGroupedByApprovalStatus()).thenReturn(List.of(
                new Object[]{"DRAFT", 5L},
                new Object[]{"PENDING", 3L},
                new Object[]{"APPROVED", 12L},
                new Object[]{"REJECTED", 2L}
        ));
        when(profileSkillRepository.findTopPopularSkills(PageRequest.of(0, 10))).thenReturn(List.of());
        when(interviewRequestRepository.countInterviewsGroupedByStatus()).thenReturn(List.of());
        when(userRepository.countNewRegistrationsByDaySince(any(LocalDateTime.class))).thenReturn(List.of());

        AdminDashboardStatsDto stats = dashboardService.getDashboardStats();

        assertEquals(22L, stats.getTotalProfiles());
        assertEquals(12L, stats.getPublicProfiles());
        assertEquals(3L, stats.getPendingProfiles());
        assertEquals(List.of(5L, 3L, 12L, 2L), stats.getProfileStatusCounts());

        // Đảm bảo tuyệt đối không gọi findAll() tải toàn bộ bảng lên bộ nhớ
        verify(profileRepository, never()).findAll();
        verify(profileSkillRepository, never()).findAll();
        verify(interviewRequestRepository, never()).findAll();
        verify(userRepository, never()).findAll();
    }

    @Test
    @DisplayName("T4E7AB7-2: Lấy Top 10 kỹ năng phổ biến qua truy vấn GROUP BY + PageRequest(0, 10)")
    void getDashboardStats_ReturnsTopPopularSkills() {
        when(profileRepository.countProfilesGroupedByApprovalStatus()).thenReturn(List.of());
        when(profileSkillRepository.findTopPopularSkills(PageRequest.of(0, 10))).thenReturn(List.of(
                new Object[]{"Java", 25L},
                new Object[]{"Spring Boot", 18L},
                new Object[]{"MySQL", 14L}
        ));
        when(interviewRequestRepository.countInterviewsGroupedByStatus()).thenReturn(List.of());
        when(userRepository.countNewRegistrationsByDaySince(any(LocalDateTime.class))).thenReturn(List.of());

        AdminDashboardStatsDto stats = dashboardService.getDashboardStats();

        assertEquals(List.of("Java", "Spring Boot", "MySQL"), stats.getTopSkillLabels());
        assertEquals(List.of(25L, 18L, 14L), stats.getTopSkillCounts());
        verify(profileSkillRepository).findTopPopularSkills(PageRequest.of(0, 10));
    }

    @Test
    @DisplayName("T4E7AB7-3: Thống kê số yêu cầu phỏng vấn theo trạng thái bằng GROUP BY")
    void getDashboardStats_AggregatesInterviewsByStatus() {
        when(profileRepository.countProfilesGroupedByApprovalStatus()).thenReturn(List.of());
        when(profileSkillRepository.findTopPopularSkills(PageRequest.of(0, 10))).thenReturn(List.of());
        when(interviewRequestRepository.countInterviewsGroupedByStatus()).thenReturn(List.of(
                new Object[]{"PENDING", 4L},
                new Object[]{"FORWARDED", 3L},
                new Object[]{"ACCEPTED", 6L},
                new Object[]{"DECLINED", 2L},
                new Object[]{"CANCELLED", 1L}
        ));
        when(userRepository.countNewRegistrationsByDaySince(any(LocalDateTime.class))).thenReturn(List.of());

        AdminDashboardStatsDto stats = dashboardService.getDashboardStats();

        assertEquals(16L, stats.getTotalInterviews());
        assertEquals(6L, stats.getAcceptedInterviews());
        assertEquals(List.of(4L, 3L, 6L, 2L, 1L), stats.getInterviewStatusCounts());
    }

    @Test
    @DisplayName("T4E7AB7-4: Thống kê số đăng ký mới 30 ngày gần nhất đầy đủ 30 mốc ngày liên tục")
    void getDashboardStats_BuildsContinuous30DayRegistrationSeries() {
        LocalDate today = LocalDate.now();
        LocalDate twoDaysAgo = today.minusDays(2);

        when(profileRepository.countProfilesGroupedByApprovalStatus()).thenReturn(List.of());
        when(profileSkillRepository.findTopPopularSkills(PageRequest.of(0, 10))).thenReturn(List.of());
        when(interviewRequestRepository.countInterviewsGroupedByStatus()).thenReturn(List.of());
        when(userRepository.countNewRegistrationsByDaySince(any(LocalDateTime.class))).thenReturn(List.of(
                new Object[]{twoDaysAgo, 3L},
                new Object[]{today, 5L}
        ));

        AdminDashboardStatsDto stats = dashboardService.getDashboardStats();

        assertEquals(30, stats.getRegistrationDateLabels().size());
        assertEquals(30, stats.getRegistrationDailyCounts().size());
        assertEquals(8L, stats.getNewRegistrationsLast30Days());
        assertEquals(5L, stats.getRegistrationDailyCounts().get(29));
        assertEquals(3L, stats.getRegistrationDailyCounts().get(27));
        assertEquals(0L, stats.getRegistrationDailyCounts().get(28));
    }

    @Test
    @DisplayName("T4E7AB7-5: Xử lý an toàn khi CSDL trống (không có dữ liệu)")
    void getDashboardStats_EmptyDatabase_ReturnsSafeZeros() {
        when(profileRepository.countProfilesGroupedByApprovalStatus()).thenReturn(List.of());
        when(profileSkillRepository.findTopPopularSkills(PageRequest.of(0, 10))).thenReturn(List.of());
        when(interviewRequestRepository.countInterviewsGroupedByStatus()).thenReturn(List.of());
        when(userRepository.countNewRegistrationsByDaySince(any(LocalDateTime.class))).thenReturn(List.of());

        AdminDashboardStatsDto stats = dashboardService.getDashboardStats();

        assertEquals(0L, stats.getTotalProfiles());
        assertEquals(0L, stats.getTotalInterviews());
        assertEquals(0L, stats.getNewRegistrationsLast30Days());
        assertTrue(stats.getTopSkillLabels().isEmpty());
        assertEquals(30, stats.getRegistrationDailyCounts().size());
    }
}
