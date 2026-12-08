package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.dto.ProfileCompletenessDto.MissingSectionItem;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Dịch vụ tính % Mức hoàn thiện hồ sơ theo trọng số từng phần (Task T4E7AAD):
 * - Thông tin cơ bản (6 trường): 25%  (#section-basic-info)
 * - Ảnh đại diện:               10%  (#section-avatar)
 * - Quá trình học vấn (>= 1):   15%  (#section-educations)
 * - Kỹ năng chuyên môn (>= 3):  20%  (1-2 kỹ năng đạt bán phần 10%) (#section-skills)
 * - Dự án cá nhân (>= 1):       20%  (#section-projects)
 * - Chứng chỉ (>= 1):           10%  (#section-certificates)
 * Tổng trọng số = 100% (xem chi tiết tại docs/profile-completeness-formula.md).
 */
@Service
public class ProfileCompletenessService {

    public static final int WEIGHT_BASIC_INFO = 25;
    public static final int WEIGHT_AVATAR = 10;
    public static final int WEIGHT_EDUCATIONS = 15;
    public static final int WEIGHT_SKILLS_FULL = 20;
    public static final int WEIGHT_SKILLS_PARTIAL = 10;
    public static final int MIN_SKILLS_FOR_FULL_SCORE = 3;
    public static final int WEIGHT_PROJECTS = 20;
    public static final int WEIGHT_CERTIFICATES = 10;
    public static final int TOTAL_SECTIONS = 6;

    /**
     * Tính toán mức hoàn thiện hồ sơ (0% - 100%) và danh sách chi tiết các phần còn thiếu.
     */
    public ProfileCompletenessDto calculate(
            User user,
            Profile profile,
            int educationCount,
            int skillCount,
            int projectCount,
            int certificateCount) {

        int totalScore = 0;
        int completedSections = 0;
        List<MissingSectionItem> missingItems = new ArrayList<>();

        // 1. Thông tin cơ bản (25%): đủ 6 trường Họ tên, Ngày sinh, SĐT, Vị trí mong muốn, Nơi làm việc, Giới thiệu
        List<String> missingBasicFields = collectMissingBasicFields(user, profile);
        if (missingBasicFields.isEmpty()) {
            totalScore += WEIGHT_BASIC_INFO;
            completedSections++;
        } else {
            missingItems.add(new MissingSectionItem(
                    "Thông tin cơ bản",
                    "Còn thiếu: " + String.join(", ", missingBasicFields),
                    WEIGHT_BASIC_INFO,
                    "section-basic-info"
            ));
        }

        // 2. Ảnh đại diện (10%)
        boolean hasAvatar = profile != null && hasText(profile.getAvatarUrl());
        if (hasAvatar) {
            totalScore += WEIGHT_AVATAR;
            completedSections++;
        } else {
            missingItems.add(new MissingSectionItem(
                    "Ảnh đại diện",
                    "Tải ảnh đại diện cá nhân JPG/PNG (tối đa 2MB)",
                    WEIGHT_AVATAR,
                    "section-avatar"
            ));
        }

        // 3. Học vấn (15%): tối thiểu 1 mục học vấn
        if (educationCount >= 1) {
            totalScore += WEIGHT_EDUCATIONS;
            completedSections++;
        } else {
            missingItems.add(new MissingSectionItem(
                    "Quá trình học vấn",
                    "Thêm tối thiểu 1 thông tin trường học / chuyên ngành",
                    WEIGHT_EDUCATIONS,
                    "section-educations"
            ));
        }

        // 4. Kỹ năng chuyên môn (20%): >= 3 kỹ năng đạt 20%; 1-2 kỹ năng đạt bán phần 10%
        if (skillCount >= MIN_SKILLS_FOR_FULL_SCORE) {
            totalScore += WEIGHT_SKILLS_FULL;
            completedSections++;
        } else if (skillCount > 0) {
            totalScore += WEIGHT_SKILLS_PARTIAL;
            int remainingSkills = MIN_SKILLS_FOR_FULL_SCORE - skillCount;
            missingItems.add(new MissingSectionItem(
                    "Kỹ năng chuyên môn",
                    String.format("Hiện có %d/%d kỹ năng — bổ sung thêm %d kỹ năng để đạt trọn %d%%",
                            skillCount, MIN_SKILLS_FOR_FULL_SCORE, remainingSkills, WEIGHT_SKILLS_FULL),
                    WEIGHT_SKILLS_FULL - WEIGHT_SKILLS_PARTIAL,
                    "section-skills"
            ));
        } else {
            missingItems.add(new MissingSectionItem(
                    "Kỹ năng chuyên môn",
                    "Chọn tối thiểu " + MIN_SKILLS_FOR_FULL_SCORE + " kỹ năng từ danh mục kèm mức tự chấm 1–5",
                    WEIGHT_SKILLS_FULL,
                    "section-skills"
            ));
        }

        // 5. Dự án cá nhân (20%): tối thiểu 1 dự án
        if (projectCount >= 1) {
            totalScore += WEIGHT_PROJECTS;
            completedSections++;
        } else {
            missingItems.add(new MissingSectionItem(
                    "Dự án cá nhân",
                    "Thêm tối thiểu 1 dự án thực tế kèm link GitHub",
                    WEIGHT_PROJECTS,
                    "section-projects"
            ));
        }

        // 6. Chứng chỉ & File minh chứng (10%): tối thiểu 1 chứng chỉ
        if (certificateCount >= 1) {
            totalScore += WEIGHT_CERTIFICATES;
            completedSections++;
        } else {
            missingItems.add(new MissingSectionItem(
                    "Chứng chỉ & Minh chứng",
                    "Thêm tối thiểu 1 chứng chỉ kèm file minh chứng (PDF/JPG/PNG)",
                    WEIGHT_CERTIFICATES,
                    "section-certificates"
            ));
        }

        int boundedScore = Math.max(0, Math.min(100, totalScore));
        String statusLabel = resolveStatusLabel(boundedScore);
        String progressBarClass = resolveProgressBarClass(boundedScore);

        return new ProfileCompletenessDto(
                boundedScore,
                statusLabel,
                progressBarClass,
                completedSections,
                TOTAL_SECTIONS,
                missingItems
        );
    }

    private List<String> collectMissingBasicFields(User user, Profile profile) {
        List<String> missing = new ArrayList<>();
        if (user == null || !hasText(user.getFullName())) {
            missing.add("Họ và tên");
        }
        if (profile == null || profile.getDateOfBirth() == null) {
            missing.add("Ngày sinh");
        }
        if (user == null || !hasText(user.getPhone())) {
            missing.add("Số điện thoại");
        }
        if (profile == null || !hasText(profile.getHeadline())) {
            missing.add("Vị trí mong muốn");
        }
        if (profile == null || !hasText(profile.getLocation())) {
            missing.add("Nơi làm việc mong muốn");
        }
        if (profile == null || !hasText(profile.getBio())) {
            missing.add("Giới thiệu bản thân");
        }
        return missing;
    }

    private String resolveStatusLabel(int percentage) {
        if (percentage >= 100) {
            return "Hồ sơ đã hoàn thiện 100% — Sẵn sàng gửi duyệt!";
        }
        if (percentage >= 80) {
            return "Hồ sơ khá hoàn thiện — Chỉ còn vài chi tiết nhỏ";
        }
        if (percentage >= 40) {
            return "Hồ sơ đang hoàn thiện dần — Hãy bổ sung thêm các phần thiếu";
        }
        return "Hồ sơ còn thiếu nhiều thông tin quan trọng";
    }

    private String resolveProgressBarClass(int percentage) {
        if (percentage >= 100) {
            return "bg-success";
        }
        if (percentage >= 80) {
            return "bg-info";
        }
        if (percentage >= 40) {
            return "bg-warning";
        }
        return "bg-danger";
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
