package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CandidateProfileSpecification;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ tìm kiếm & lọc Ứng viên công khai cho Đối tác tại /partner/candidates (Task T4E7AB1):
 * - Sử dụng Spring Data JPA Specification động (CandidateProfileSpecification).
 * - Chỉ trả về các hồ sơ Công khai (APPROVED + PUBLIC + openToWork).
 * - Hỗ trợ lọc nhiều kỹ năng kèm mức tối thiểu, từ khóa (họ tên/vị trí), nơi làm việc,
 *   sắp xếp theo mức hoàn thiện (completeness) hoặc mới cập nhật (updated) và phân trang.
 */
@Service
public class PartnerCandidateSearchService {

    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final ProfileSkillRepository profileSkillRepository;
    private final SkillRepository skillRepository;
    private final AvatarService avatarService;
    private final ProfilePreviewService profilePreviewService;

    public PartnerCandidateSearchService(
            ProfileRepository profileRepository,
            UserRepository userRepository,
            ProfileSkillRepository profileSkillRepository,
            SkillRepository skillRepository,
            AvatarService avatarService,
            ProfilePreviewService profilePreviewService) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.profileSkillRepository = profileSkillRepository;
        this.skillRepository = skillRepository;
        this.avatarService = avatarService;
        this.profilePreviewService = profilePreviewService;
    }

    @Transactional(readOnly = true)
    public List<Skill> listFilterableSkills() {
        return skillRepository.findByHiddenFalseOrderByCategoryAscNameAsc();
    }

    /**
     * Tìm kiếm ứng viên Công khai bằng JPA Specification + Pageable (Sort theo completeness hoặc updatedAt).
     * Tải batch User và ProfileSkill theo trang kết quả để tránh N+1.
     */
    @Transactional(readOnly = true)
    public Page<CandidateCardDto> searchPublicCandidates(CandidateSearchFilterDto filter) {
        CandidateSearchFilterDto safeFilter = filter != null ? filter : new CandidateSearchFilterDto();
        Specification<Profile> spec = CandidateProfileSpecification.build(safeFilter);
        Sort sort = resolveSort(safeFilter.getSortBy());
        Pageable pageable = PageRequest.of(safeFilter.getPage(), safeFilter.getSize(), sort);

        Page<Profile> profilePage = profileRepository.findAll(spec, pageable);
        List<Profile> profiles = profilePage.getContent();
        if (profiles.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, profilePage.getTotalElements());
        }

        // Batch-load Users (1 query)
        List<Long> userIds = profiles.stream().map(Profile::getUserId).distinct().toList();
        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        // Batch-load ProfileSkills + Skills (2 queries cố định cho cả trang, không N+1)
        List<Long> profileIds = profiles.stream().map(Profile::getId).toList();
        List<ProfileSkill> allProfileSkills = profileSkillRepository.findByProfileIdIn(profileIds);
        List<Long> allSkillIds = allProfileSkills.stream().map(ProfileSkill::getSkillId).distinct().toList();
        Map<Long, Skill> skillMap = allSkillIds.isEmpty()
                ? Map.of()
                : skillRepository.findAllById(allSkillIds).stream()
                        .collect(Collectors.toMap(Skill::getId, Function.identity()));

        Map<Long, List<StudentSkillViewDto>> skillsByProfileId = new HashMap<>();
        for (ProfileSkill ps : allProfileSkills) {
            Skill skill = skillMap.get(ps.getSkillId());
            if (skill != null) {
                int level = ps.getProficiencyLevel() != null ? ps.getProficiencyLevel() : 3;
                StudentSkillViewDto view = new StudentSkillViewDto(
                        ps.getId(),
                        skill.getId(),
                        skill.getName(),
                        skill.getCategory(),
                        level,
                        MySkillService.LEVEL_TITLES.getOrDefault(level, "Mức " + level),
                        MySkillService.LEVEL_DESCRIPTIONS.getOrDefault(level, "")
                );
                skillsByProfileId.computeIfAbsent(ps.getProfileId(), k -> new ArrayList<>()).add(view);
            }
        }
        skillsByProfileId.values().forEach(list ->
                list.sort(Comparator.comparing(StudentSkillViewDto::getProficiencyLevel).reversed()
                        .thenComparing(StudentSkillViewDto::getSkillName)));

        List<CandidateCardDto> cards = new ArrayList<>();
        for (Profile p : profiles) {
            User u = userMap.get(p.getUserId());
            String fullName = (u != null && u.getFullName() != null && !u.getFullName().isBlank())
                    ? u.getFullName()
                    : "Ứng viên #" + p.getId();
            cards.add(new CandidateCardDto(
                    p.getId(),
                    fullName,
                    p.getAvatarUrl(),
                    avatarService.extractInitialFromName(fullName),
                    p.getHeadline(),
                    p.getLocation(),
                    shortenBio(p.getBio()),
                    p.getCompletenessScore(),
                    p.getUpdatedAt(),
                    skillsByProfileId.getOrDefault(p.getId(), List.of())
            ));
        }

        return new PageImpl<>(cards, pageable, profilePage.getTotalElements());
    }

    /**
     * Đối tác xem chi tiết 1 hồ sơ Công khai (chặn xem hồ sơ Riêng tư/Chờ duyệt/Bị từ chối; ẩn Email & SĐT).
     */
    @Transactional(readOnly = true)
    public ProfilePreviewDto getPublicCandidateDetail(Long profileId) {
        ProfilePreviewDto preview = profilePreviewService.getProfilePreviewById(profileId);
        boolean isPublicApproved = ProfileApprovalStatus.APPROVED.name().equalsIgnoreCase(preview.getApprovalStatus())
                && "PUBLIC".equalsIgnoreCase(preview.getVisibility())
                && preview.isOpenToWork();
        if (!isPublicApproved) {
            throw new ResourceNotFoundException("Hồ sơ ứng viên công khai", profileId);
        }
        return preview;
    }

    Sort resolveSort(String sortBy) {
        if ("completeness".equalsIgnoreCase(sortBy)) {
            return Sort.by(Sort.Direction.DESC, "completenessScore")
                    .and(Sort.by(Sort.Direction.DESC, "updatedAt"));
        }
        return Sort.by(Sort.Direction.DESC, "updatedAt")
                .and(Sort.by(Sort.Direction.DESC, "id"));
    }

    private String shortenBio(String bio) {
        if (bio == null || bio.isBlank()) {
            return "Ứng viên chưa cập nhật giới thiệu ngắn.";
        }
        String trimmed = bio.trim();
        return trimmed.length() > 140 ? trimmed.substring(0, 140) + "..." : trimmed;
    }
}
