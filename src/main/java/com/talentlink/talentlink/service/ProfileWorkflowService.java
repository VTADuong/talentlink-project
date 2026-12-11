package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ProfileCompletenessDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.repository.CertificateRepository;
import com.talentlink.talentlink.repository.EducationRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ProjectRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý luồng trạng thái Hồ sơ sinh viên (Task T4E7AAE):
 * - Chuỗi trạng thái: Riêng tư (DRAFT) → Chờ duyệt (PENDING) → Công khai (APPROVED) / Bị từ chối (REJECTED).
 * - Chỉ cho phép gửi duyệt khi hồ sơ hoàn thiện >= 60% VÀ có ít nhất 3 kỹ năng.
 * - Sinh viên có thể rút về Riêng tư (DRAFT) bất kỳ lúc nào (từ PENDING, APPROVED, REJECTED).
 * - Hồ sơ Bị từ chối (REJECTED) sửa xong được gửi duyệt lại (REJECTED → PENDING).
 * - Mọi thao tác chuyển sai thứ tự đều bị chặn bằng BusinessException.
 */
@Service
public class ProfileWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(ProfileWorkflowService.class);

    public static final int MIN_COMPLETENESS_TO_SUBMIT = 60;
    public static final int MIN_SKILLS_TO_SUBMIT = 3;

    private final ProfileRepository profileRepository;
    private final MyProfileService myProfileService;
    private final EducationRepository educationRepository;
    private final ProfileSkillRepository profileSkillRepository;
    private final ProjectRepository projectRepository;
    private final CertificateRepository certificateRepository;
    private final ProfileCompletenessService completenessService;

    public ProfileWorkflowService(
            ProfileRepository profileRepository,
            MyProfileService myProfileService,
            EducationRepository educationRepository,
            ProfileSkillRepository profileSkillRepository,
            ProjectRepository projectRepository,
            CertificateRepository certificateRepository,
            ProfileCompletenessService completenessService) {
        this.profileRepository = profileRepository;
        this.myProfileService = myProfileService;
        this.educationRepository = educationRepository;
        this.profileSkillRepository = profileSkillRepository;
        this.projectRepository = projectRepository;
        this.certificateRepository = certificateRepository;
        this.completenessService = completenessService;
    }

    /**
     * Kiểm tra tính hợp lệ của bước chuyển trạng thái (State Machine Guard).
     * Chặn mọi bước chuyển sai thứ tự (vd: DRAFT -> APPROVED, REJECTED -> APPROVED, APPROVED -> PENDING...).
     */
    public void validateTransition(ProfileApprovalStatus current, ProfileApprovalStatus target) {
        if (!current.canTransitionTo(target)) {
            throw new BusinessException(
                    String.format("Không thể chuyển trạng thái hồ sơ từ [%s] sang [%s] (chuyển sai thứ tự quy trình duyệt)!",
                            current.getVietnameseLabel(), target.getVietnameseLabel()),
                    "/me/profile");
        }
    }

    /**
     * Sinh viên gửi duyệt hồ sơ:
     * - Chỉ hợp lệ từ trạng thái Riêng tư (DRAFT) hoặc Bị từ chối (REJECTED).
     * - Bắt buộc hoàn thiện >= 60% VÀ có tối thiểu 3 kỹ năng.
     */
    @Transactional
    public Profile submitForApproval(String currentEmail) {
        User user = myProfileService.getCurrentUser(currentEmail);
        Profile profile = myProfileService.getOrCreateMyProfile(currentEmail);
        ProfileApprovalStatus currentStatus = ProfileApprovalStatus.fromCode(profile.getApprovalStatus());

        // 1. Kiểm tra chuyển trạng thái đúng thứ tự (chỉ cho phép DRAFT -> PENDING hoặc REJECTED -> PENDING)
        if (currentStatus == ProfileApprovalStatus.PENDING) {
            throw new BusinessException(
                    "Hồ sơ của bạn hiện đang ở trạng thái [Chờ duyệt], không thể gửi duyệt trùng lặp!",
                    "/me/profile");
        }
        if (currentStatus == ProfileApprovalStatus.APPROVED) {
            throw new BusinessException(
                    "Hồ sơ của bạn đã ở trạng thái [Công khai], không thể chuyển ngược về [Chờ duyệt]!",
                    "/me/profile");
        }
        validateTransition(currentStatus, ProfileApprovalStatus.PENDING);

        // 2. Kiểm tra điều kiện đủ để gửi duyệt: hoàn thiện >= 60% và có ít nhất 3 kỹ năng
        int educationCount = educationRepository.findByProfileIdOrderByStartDateDescIdDesc(profile.getId()).size();
        int skillCount = profileSkillRepository.findByProfileId(profile.getId()).size();
        int projectCount = (int) projectRepository.countByProfileId(profile.getId());
        int certificateCount = certificateRepository.findByProfileIdOrderByIssueDateDescIdDesc(profile.getId()).size();

        ProfileCompletenessDto completeness = completenessService.calculate(
                user, profile, educationCount, skillCount, projectCount, certificateCount);

        if (completeness.getPercentage() < MIN_COMPLETENESS_TO_SUBMIT && skillCount < MIN_SKILLS_TO_SUBMIT) {
            throw new BusinessException(
                    String.format("Chưa đủ điều kiện gửi duyệt! Hồ sơ hiện mới đạt %d%% (yêu cầu >= %d%%) và có %d kỹ năng (yêu cầu tối thiểu %d kỹ năng).",
                            completeness.getPercentage(), MIN_COMPLETENESS_TO_SUBMIT, skillCount, MIN_SKILLS_TO_SUBMIT),
                    "/me/profile");
        }
        if (completeness.getPercentage() < MIN_COMPLETENESS_TO_SUBMIT) {
            throw new BusinessException(
                    String.format("Chưa đủ điều kiện gửi duyệt! Hồ sơ hiện mới hoàn thiện %d%% (yêu cầu tối thiểu %d%%). Hãy bổ sung các phần còn thiếu.",
                            completeness.getPercentage(), MIN_COMPLETENESS_TO_SUBMIT),
                    "/me/profile");
        }
        if (skillCount < MIN_SKILLS_TO_SUBMIT) {
            throw new BusinessException(
                    String.format("Chưa đủ điều kiện gửi duyệt! Hồ sơ hiện mới có %d kỹ năng (yêu cầu tối thiểu %d kỹ năng).",
                            skillCount, MIN_SKILLS_TO_SUBMIT),
                    "/me/profile");
        }

        // 3. Chuyển sang trạng thái Chờ duyệt (PENDING) và đồng bộ điểm hoàn thiện hồ sơ
        LocalDateTime now = LocalDateTime.now();
        profile.setApprovalStatus(ProfileApprovalStatus.PENDING.name());
        profile.setCompletenessScore(completeness.getPercentage());
        profile.setVisibility("PRIVATE");
        profile.setOpenToWork(false);
        profile.setSubmittedAt(now);
        profile.setRejectionReason(null);
        profile.setUpdatedAt(now);

        Profile saved = profileRepository.save(profile);
        log.info("[T4E7AAE - GỬI DUYỆT] Sinh viên [{}] đã chuyển hồ sơ #{} từ [{}] sang [Chờ duyệt] (Hoàn thiện: {}%, Kỹ năng: {}).",
                currentEmail, saved.getId(), currentStatus.getVietnameseLabel(), completeness.getPercentage(), skillCount);
        return saved;
    }

    /**
     * Sinh viên rút hồ sơ về trạng thái Riêng tư (DRAFT) bất kỳ lúc nào
     * (từ Chờ duyệt, Công khai hoặc Bị từ chối).
     */
    @Transactional
    public Profile withdrawToPrivate(String currentEmail) {
        Profile profile = myProfileService.getOrCreateMyProfile(currentEmail);
        ProfileApprovalStatus currentStatus = ProfileApprovalStatus.fromCode(profile.getApprovalStatus());

        if (currentStatus == ProfileApprovalStatus.DRAFT) {
            throw new BusinessException(
                    "Hồ sơ của bạn hiện đã ở trạng thái [Riêng tư]!",
                    "/me/profile");
        }
        validateTransition(currentStatus, ProfileApprovalStatus.DRAFT);

        LocalDateTime now = LocalDateTime.now();
        profile.setApprovalStatus(ProfileApprovalStatus.DRAFT.name());
        profile.setVisibility("PRIVATE");
        profile.setOpenToWork(false);
        profile.setUpdatedAt(now);

        Profile saved = profileRepository.save(profile);
        log.info("[T4E7AAE - RÚT RIÊNG TƯ] Sinh viên [{}] đã rút hồ sơ #{} từ [{}] về [Riêng tư].",
                currentEmail, saved.getId(), currentStatus.getVietnameseLabel());
        return saved;
    }
}
