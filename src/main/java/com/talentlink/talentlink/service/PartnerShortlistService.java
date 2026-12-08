package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.dto.StudentSkillViewDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ShortlistRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý Shortlist ứng viên của Đối tác (Task T4E7AB3):
 * - Thêm ứng viên Công khai vào Shortlist kèm ghi chú riêng; chặn thêm trùng.
 * - Cập nhật ghi chú riêng và bỏ ứng viên khỏi Shortlist.
 * - Hiển thị trang Shortlist của tôi có phân trang (batch-load tránh N+1).
 */
@Service
public class PartnerShortlistService {

    public static final int MAX_NOTE_LENGTH = 1000;
    public static final int DEFAULT_PAGE_SIZE = 6;

    private final ShortlistRepository shortlistRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ProfileSkillRepository profileSkillRepository;
    private final SkillRepository skillRepository;
    private final AvatarService avatarService;

    public PartnerShortlistService(
            ShortlistRepository shortlistRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            ProfileSkillRepository profileSkillRepository,
            SkillRepository skillRepository,
            AvatarService avatarService) {
        this.shortlistRepository = shortlistRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.profileSkillRepository = profileSkillRepository;
        this.skillRepository = skillRepository;
        this.avatarService = avatarService;
    }

    /**
     * Thêm ứng viên Công khai vào Shortlist kèm ghi chú riêng; chặn thêm trùng.
     */
    @Transactional
    public ShortlistItem addToShortlist(String partnerEmail, Long profileId, String privateNote) {
        User partner = requirePartner(partnerEmail);
        Profile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ ứng viên công khai", profileId));

        if (!isPublicApproved(profile)) {
            throw new ResourceNotFoundException("Hồ sơ ứng viên công khai", profileId);
        }

        if (shortlistRepository.existsByPartnerUserIdAndProfileId(partner.getId(), profileId)) {
            throw new BusinessException("Ứng viên này đã có trong danh sách Shortlist của bạn! Không thể thêm trùng.");
        }

        String sanitizedNote = sanitizeNote(privateNote);
        LocalDateTime now = LocalDateTime.now();

        ShortlistItem item = new ShortlistItem();
        item.setPartnerUserId(partner.getId());
        item.setProfileId(profileId);
        item.setPrivateNote(sanitizedNote);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        return shortlistRepository.save(item);
    }

    /**
     * Cập nhật ghi chú riêng của Đối tác cho một ứng viên đã nằm trong Shortlist.
     */
    @Transactional
    public ShortlistItem updatePrivateNote(String partnerEmail, Long profileId, String privateNote) {
        User partner = requirePartner(partnerEmail);
        ShortlistItem item = shortlistRepository.findByPartnerUserIdAndProfileId(partner.getId(), profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Ứng viên trong Shortlist", profileId));

        item.setPrivateNote(sanitizeNote(privateNote));
        item.setUpdatedAt(LocalDateTime.now());
        return shortlistRepository.save(item);
    }

    /**
     * Bỏ ứng viên khỏi Shortlist của Đối tác hiện tại.
     */
    @Transactional
    public void removeFromShortlist(String partnerEmail, Long profileId) {
        User partner = requirePartner(partnerEmail);
        ShortlistItem item = shortlistRepository.findByPartnerUserIdAndProfileId(partner.getId(), profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Ứng viên trong Shortlist", profileId));
        shortlistRepository.delete(item);
    }

    /**
     * Lấy bản ghi Shortlist (nếu có) của Đối tác cho 1 hồ sơ cụ thể (dùng trên trang chi tiết).
     */
    @Transactional(readOnly = true)
    public Optional<ShortlistItem> findShortlistItem(String partnerEmail, Long profileId) {
        if (partnerEmail == null || partnerEmail.isBlank() || profileId == null) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .flatMap(partner -> shortlistRepository.findByPartnerUserIdAndProfileId(partner.getId(), profileId));
    }

    /**
     * Batch-load trạng thái Shortlist cho toàn bộ ứng viên trên 1 trang tìm kiếm (1 query duy nhất).
     */
    @Transactional(readOnly = true)
    public Map<Long, ShortlistItem> getShortlistMapForProfiles(String partnerEmail, Collection<Long> profileIds) {
        if (partnerEmail == null || partnerEmail.isBlank() || profileIds == null || profileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Optional<User> partnerOpt = userRepository.findByEmailIgnoreCase(partnerEmail.trim());
        if (partnerOpt.isEmpty()) {
            return Collections.emptyMap();
        }
        return shortlistRepository.findByPartnerUserIdAndProfileIdIn(partnerOpt.get().getId(), profileIds)
                .stream()
                .collect(Collectors.toMap(ShortlistItem::getProfileId, Function.identity(), (a, b) -> a));
    }

    /**
     * Đếm tổng số ứng viên trong Shortlist của Đối tác.
     */
    @Transactional(readOnly = true)
    public long countMyShortlist(String partnerEmail) {
        if (partnerEmail == null || partnerEmail.isBlank()) {
            return 0L;
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .map(partner -> shortlistRepository.countByPartnerUserId(partner.getId()))
                .orElse(0L);
    }

    /**
     * Trang Shortlist của tôi có phân trang, batch-load Profile + User + Skill (không N+1).
     */
    @Transactional(readOnly = true)
    public Page<ShortlistCardDto> getMyShortlistPage(String partnerEmail, int page, int size) {
        User partner = requirePartner(partnerEmail);
        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0 || size > 30) ? DEFAULT_PAGE_SIZE : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<ShortlistItem> itemPage = shortlistRepository
                .findByPartnerUserIdOrderByCreatedAtDescIdDesc(partner.getId(), pageable);
        List<ShortlistItem> items = itemPage.getContent();
        if (items.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, itemPage.getTotalElements());
        }

        List<Long> profileIds = items.stream().map(ShortlistItem::getProfileId).distinct().toList();
        Map<Long, Profile> profileMap = profileRepository.findAllById(profileIds).stream()
                .collect(Collectors.toMap(Profile::getId, Function.identity()));

        List<Long> userIds = profileMap.values().stream().map(Profile::getUserId).distinct().toList();
        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        List<ProfileSkill> allProfileSkills = profileSkillRepository.findByProfileIdIn(profileIds);
        List<Long> skillIds = allProfileSkills.stream().map(ProfileSkill::getSkillId).distinct().toList();
        Map<Long, Skill> skillMap = skillIds.isEmpty()
                ? Map.of()
                : skillRepository.findAllById(skillIds).stream()
                        .collect(Collectors.toMap(Skill::getId, Function.identity()));

        Map<Long, List<StudentSkillViewDto>> skillsByProfileId = new HashMap<>();
        for (ProfileSkill ps : allProfileSkills) {
            Skill skill = skillMap.get(ps.getSkillId());
            if (skill != null) {
                int level = ps.getProficiencyLevel() != null ? ps.getProficiencyLevel() : 3;
                skillsByProfileId.computeIfAbsent(ps.getProfileId(), k -> new ArrayList<>())
                        .add(new StudentSkillViewDto(
                                ps.getId(),
                                skill.getId(),
                                skill.getName(),
                                skill.getCategory(),
                                level,
                                MySkillService.LEVEL_TITLES.getOrDefault(level, "Mức " + level),
                                MySkillService.LEVEL_DESCRIPTIONS.getOrDefault(level, "")
                        ));
            }
        }
        skillsByProfileId.values().forEach(list -> list.sort(
                Comparator.comparing(StudentSkillViewDto::getProficiencyLevel).reversed()
                        .thenComparing(StudentSkillViewDto::getSkillName)));

        List<ShortlistCardDto> cards = new ArrayList<>();
        for (ShortlistItem item : items) {
            Profile profile = profileMap.get(item.getProfileId());
            User student = profile != null ? userMap.get(profile.getUserId()) : null;
            String fullName = (student != null && student.getFullName() != null && !student.getFullName().isBlank())
                    ? student.getFullName()
                    : "Ứng viên #" + item.getProfileId();

            cards.add(new ShortlistCardDto(
                    item.getId(),
                    item.getProfileId(),
                    fullName,
                    profile != null ? profile.getAvatarUrl() : null,
                    avatarService.extractInitialFromName(fullName),
                    profile != null ? profile.getHeadline() : null,
                    profile != null ? profile.getLocation() : null,
                    profile != null ? profile.getCompletenessScore() : 0,
                    profile != null && isPublicApproved(profile),
                    item.getPrivateNote(),
                    item.getCreatedAt(),
                    item.getUpdatedAt(),
                    skillsByProfileId.getOrDefault(item.getProfileId(), List.of())
            ));
        }

        return new PageImpl<>(cards, pageable, itemPage.getTotalElements());
    }

    private User requirePartner(String partnerEmail) {
        if (partnerEmail == null || partnerEmail.isBlank()) {
            throw new ResourceNotFoundException("Tài khoản Đối tác", "trống");
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Tài khoản Đối tác", partnerEmail));
    }

    private boolean isPublicApproved(Profile profile) {
        return profile != null
                && ProfileApprovalStatus.APPROVED.name().equalsIgnoreCase(profile.getApprovalStatus())
                && "PUBLIC".equalsIgnoreCase(profile.getVisibility())
                && profile.isOpenToWork();
    }

    private String sanitizeNote(String privateNote) {
        if (privateNote == null) {
            return null;
        }
        String trimmed = privateNote.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new BusinessException("Ghi chú riêng không được vượt quá " + MAX_NOTE_LENGTH + " ký tự.");
        }
        return trimmed;
    }
}
