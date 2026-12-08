package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.Certificate;
import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.Project;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.ProfileRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ xây dựng Trang xem trước hồ sơ đúng như Đối tác sẽ thấy (Task T4E7AAC):
 * - Sử dụng truy vấn gộp duy nhất (LEFT JOIN FETCH + @EntityGraph) từ ProfileRepository
 *   để tải đồng thời User, Học vấn, Kỹ năng + Danh mục kỹ năng, Dự án, Chứng chỉ — KHÔNG có N+1.
 * - Ẩn tuyệt đối Email và Số điện thoại khỏi DTO trả về góc nhìn Đối tác.
 */
@Service
public class ProfilePreviewService {

    private static final Logger log = LoggerFactory.getLogger(ProfilePreviewService.class);

    private final ProfileRepository profileRepository;
    private final MyProfileService myProfileService;
    private final AvatarService avatarService;

    public ProfilePreviewService(
            ProfileRepository profileRepository,
            MyProfileService myProfileService,
            AvatarService avatarService) {
        this.profileRepository = profileRepository;
        this.myProfileService = myProfileService;
        this.avatarService = avatarService;
    }

    /**
     * Tải toàn bộ hồ sơ xem trước của sinh viên đang đăng nhập chỉ bằng 1 câu SQL truy vấn gộp
     * (ProfileRepository.findFullProfileByUserEmail với LEFT JOIN FETCH + @EntityGraph).
     */
    @Transactional
    public ProfilePreviewDto getMyProfilePreview(String currentEmail) {
        log.info("[T4E7AAC - PROFILE PREVIEW] Bắt đầu truy vấn gộp (LEFT JOIN FETCH / @EntityGraph, không N+1) cho email [{}]", currentEmail);

        Optional<Profile> fullProfileOpt = profileRepository.findFullProfileByUserEmail(currentEmail);
        Profile fullProfile;
        if (fullProfileOpt.isPresent()) {
            fullProfile = fullProfileOpt.get();
        } else {
            // Đảm bảo nếu tài khoản mới chưa có bản ghi Profile thì tự tạo rồi tải lại bằng truy vấn gộp
            myProfileService.getOrCreateMyProfile(currentEmail);
            fullProfile = profileRepository.findFullProfileByUserEmail(currentEmail)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ cho tài khoản " + currentEmail));
        }

        return mapToPartnerViewDto(fullProfile);
    }

    /**
     * Tải hồ sơ đầy đủ theo profileId bằng 1 truy vấn gộp (không N+1), ẩn email và số điện thoại.
     */
    @Transactional(readOnly = true)
    public ProfilePreviewDto getProfilePreviewById(Long profileId) {
        log.info("[T4E7AAC - PROFILE PREVIEW] Truy vấn gộp (LEFT JOIN FETCH / @EntityGraph, không N+1) cho profileId #{}", profileId);
        Profile fullProfile = profileRepository.findFullProfileById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ sinh viên", profileId));
        return mapToPartnerViewDto(fullProfile);
    }

    /**
     * Chuyển đổi đồ thị đối tượng Profile đã được fetch join đầy đủ sang ProfilePreviewDto.
     * - KHÔNG đọc thêm bất kỳ Repository nào khác (zero N+1).
     * - KHÔNG sao chép Email và Số điện thoại sang DTO.
     */
    ProfilePreviewDto mapToPartnerViewDto(Profile profile) {
        User user = profile.getUser();
        String fullName = (user != null && user.getFullName() != null && !user.getFullName().isBlank())
                ? user.getFullName()
                : "Ứng viên TalentLink";

        List<Education> sortedEducations = profile.getEducations() == null
                ? List.of()
                : profile.getEducations().stream()
                        .sorted(Comparator.comparing(Education::getStartDate, Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(Education::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList();

        Map<String, List<StudentSkillViewDto>> groupedSkills = buildGroupedSkillsFromLoadedSet(profile);

        List<Project> sortedProjects = profile.getProjects() == null
                ? List.of()
                : profile.getProjects().stream()
                        .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(Project::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList();

        List<Certificate> sortedCertificates = profile.getCertificates() == null
                ? List.of()
                : profile.getCertificates().stream()
                        .sorted(Comparator.comparing(Certificate::getIssueDate, Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(Certificate::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList();

        log.info("[T4E7AAC - PROFILE PREVIEW] Hoàn tất tổng hợp hồ sơ #{} (Học vấn: {}, Nhóm kỹ năng: {}, Dự án: {}, Chứng chỉ: {}) — Email & SĐT đã được ẩn.",
                profile.getId(), sortedEducations.size(), groupedSkills.size(), sortedProjects.size(), sortedCertificates.size());

        return new ProfilePreviewDto(
                profile.getId(),
                fullName,
                profile.getAvatarUrl(),
                avatarService.extractInitialFromName(fullName),
                profile.getDateOfBirth(),
                profile.getHeadline(),
                profile.getLocation(),
                profile.getBio(),
                profile.getYearsOfExperience(),
                profile.getVisibility(),
                profile.isOpenToWork(),
                profile.getApprovalStatus(),
                sortedEducations,
                groupedSkills,
                sortedProjects,
                sortedCertificates
        );
    }

    private Map<String, List<StudentSkillViewDto>> buildGroupedSkillsFromLoadedSet(Profile profile) {
        if (profile.getProfileSkills() == null || profile.getProfileSkills().isEmpty()) {
            return new LinkedHashMap<>();
        }

        List<StudentSkillViewDto> views = new ArrayList<>();
        for (ProfileSkill ps : profile.getProfileSkills()) {
            Skill skill = ps.getSkill();
            if (skill != null) {
                int level = ps.getProficiencyLevel() != null ? ps.getProficiencyLevel() : 3;
                String category = (skill.getCategory() != null && !skill.getCategory().isBlank())
                        ? skill.getCategory()
                        : "Khác";
                views.add(new StudentSkillViewDto(
                        ps.getId(),
                        skill.getId(),
                        skill.getName(),
                        category,
                        level,
                        MySkillService.LEVEL_TITLES.getOrDefault(level, "Mức " + level),
                        MySkillService.LEVEL_DESCRIPTIONS.getOrDefault(level, "")
                ));
            }
        }

        views.sort(Comparator.comparing(StudentSkillViewDto::getProficiencyLevel).reversed()
                .thenComparing(StudentSkillViewDto::getSkillName));

        Map<String, List<StudentSkillViewDto>> grouped = new LinkedHashMap<>();
        for (String standardCategory : AdminSkillService.SKILL_CATEGORIES) {
            List<StudentSkillViewDto> inCat = views.stream()
                    .filter(v -> v.getCategory().equalsIgnoreCase(standardCategory))
                    .toList();
            if (!inCat.isEmpty()) {
                grouped.put(standardCategory, inCat);
            }
        }
        for (StudentSkillViewDto v : views) {
            boolean matchedStandard = AdminSkillService.SKILL_CATEGORIES.stream()
                    .anyMatch(c -> c.equalsIgnoreCase(v.getCategory()));
            if (!matchedStandard) {
                grouped.computeIfAbsent(v.getCategory(), k -> new ArrayList<>()).add(v);
            }
        }
        return grouped;
    }
}
