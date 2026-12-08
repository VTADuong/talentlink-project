package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit Test cho công thức tính % Mức hoàn thiện hồ sơ theo trọng số (Task T4E7AAD):
 * - Tổng trọng số các phần = 25% + 10% + 15% + 20% + 20% + 10% = 100%.
 */
class ProfileCompletenessServiceTest {

    private ProfileCompletenessService completenessService;

    @BeforeEach
    void setUp() {
        completenessService = new ProfileCompletenessService();
    }

    @Test
    @DisplayName("T4E7AAD-1: Tổng trọng số 6 phần đúng bằng 100%")
    void weightsSum_MustEqualOneHundredPercent() {
        int sum = ProfileCompletenessService.WEIGHT_BASIC_INFO
                + ProfileCompletenessService.WEIGHT_AVATAR
                + ProfileCompletenessService.WEIGHT_EDUCATIONS
                + ProfileCompletenessService.WEIGHT_SKILLS_FULL
                + ProfileCompletenessService.WEIGHT_PROJECTS
                + ProfileCompletenessService.WEIGHT_CERTIFICATES;
        assertEquals(100, sum);
    }

    @Test
    @DisplayName("T4E7AAD-2: Hồ sơ trống mới đăng ký đạt 0% và liệt kê đủ 6 phần còn thiếu kèm anchorId")
    void calculate_EmptyNewProfile_ReturnsZeroPercentAndSixMissingSections() {
        User newUser = new User();
        newUser.setFullName("Sinh Viên Mới");
        Profile emptyProfile = new Profile();

        ProfileCompletenessDto result = completenessService.calculate(newUser, emptyProfile, 0, 0, 0, 0);

        assertEquals(0, result.getPercentage());
        assertEquals(0, result.getCompletedSections());
        assertEquals(6, result.getMissingItems().size());
        assertEquals("bg-danger", result.getProgressBarClass());
        assertFalse(result.isFullyCompleted());
        assertEquals("section-basic-info", result.getMissingItems().get(0).getAnchorId());
        assertTrue(result.getMissingItems().get(0).getDetail().contains("Ngày sinh"));
    }

    @Test
    @DisplayName("T4E7AAD-3: Chỉ hoàn thiện đủ 6 trường Thông tin cơ bản đạt đúng 25%")
    void calculate_OnlyBasicInfoCompleted_ReturnsTwentyFivePercent() {
        User user = buildFullUser();
        Profile profile = buildFullBasicProfileWithoutAvatar();

        ProfileCompletenessDto result = completenessService.calculate(user, profile, 0, 0, 0, 0);

        assertEquals(25, result.getPercentage());
        assertEquals(1, result.getCompletedSections());
        assertEquals(5, result.getMissingItems().size());
        assertTrue(result.getMissingItems().stream().noneMatch(i -> "section-basic-info".equals(i.getAnchorId())));
    }

    @Test
    @DisplayName("T4E7AAD-4: Kỹ năng đạt 1–2 mục được cộng bán phần 10% và vẫn hiện danh sách cần bổ sung +10%")
    void calculate_PartialSkillsOneOrTwo_AwardsTenPercentAndShowsRemainingTenPercent() {
        User user = buildFullUser();
        Profile profile = buildFullBasicProfileWithoutAvatar();

        ProfileCompletenessDto result = completenessService.calculate(user, profile, 0, 2, 0, 0);

        // 25% (thông tin cơ bản) + 10% (2/3 kỹ năng) = 35%
        assertEquals(35, result.getPercentage());
        assertTrue(result.getMissingItems().stream()
                .anyMatch(item -> "section-skills".equals(item.getAnchorId()) && item.getMissingWeight() == 10));
    }

    @Test
    @DisplayName("T4E7AAD-5: Hồ sơ hoàn thiện một phần (Cơ bản 25% + Avatar 10% + Học vấn 15% + 2 Kỹ năng 10% = 60%)")
    void calculate_MixedProfile_ReturnsExactWeightedSumSixtyPercent() {
        User user = buildFullUser();
        Profile profile = buildFullBasicProfileWithoutAvatar();
        profile.setAvatarUrl("/avatars/demo-avatar.png");

        ProfileCompletenessDto result = completenessService.calculate(user, profile, 1, 2, 0, 0);

        assertEquals(60, result.getPercentage());
        assertEquals(3, result.getCompletedSections());
        assertEquals("bg-warning", result.getProgressBarClass());
        assertEquals(3, result.getMissingItems().size());
    }

    @Test
    @DisplayName("T4E7AAD-6: Hồ sơ có >= 3 kỹ năng và dự án nhưng thiếu chứng chỉ đạt 90% (bg-info)")
    void calculate_MissingOnlyCertificate_ReturnsNinetyPercent() {
        User user = buildFullUser();
        Profile profile = buildFullBasicProfileWithoutAvatar();
        profile.setAvatarUrl("/avatars/demo-avatar.png");

        ProfileCompletenessDto result = completenessService.calculate(user, profile, 1, 3, 1, 0);

        assertEquals(90, result.getPercentage());
        assertEquals(5, result.getCompletedSections());
        assertEquals("bg-info", result.getProgressBarClass());
        assertEquals(1, result.getMissingItems().size());
        assertEquals("section-certificates", result.getMissingItems().get(0).getAnchorId());
        assertEquals(10, result.getMissingItems().get(0).getMissingWeight());
    }

    @Test
    @DisplayName("T4E7AAD-7: Hồ sơ hoàn thiện đầy đủ cả 6 phần đạt 100%, không còn phần thiếu")
    void calculate_AllSixSectionsCompleted_ReturnsOneHundredPercentAndEmptyMissingList() {
        User user = buildFullUser();
        Profile profile = buildFullBasicProfileWithoutAvatar();
        profile.setAvatarUrl("/avatars/demo-avatar.jpg");

        ProfileCompletenessDto result = completenessService.calculate(user, profile, 1, 4, 2, 1);

        assertEquals(100, result.getPercentage());
        assertEquals(6, result.getCompletedSections());
        assertEquals("bg-success", result.getProgressBarClass());
        assertTrue(result.isFullyCompleted());
        assertTrue(result.getMissingItems().isEmpty());
    }

    private User buildFullUser() {
        User user = new User();
        user.setFullName("Vũ Thị Ánh Dương");
        user.setPhone("0901234567");
        return user;
    }

    private Profile buildFullBasicProfileWithoutAvatar() {
        Profile profile = new Profile();
        profile.setDateOfBirth(LocalDate.of(2004, 5, 15));
        profile.setHeadline("Java Backend Fresher");
        profile.setLocation("Hà Nội");
        profile.setBio("Sinh viên năm cuối chuyên ngành Kỹ thuật Phần mềm.");
        return profile;
    }
}
