package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileReviewLog;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileReviewLogRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ Quản trị duyệt hồ sơ cho Quản trị viên tại /admin/reviews (Task T4E7AAF):
 * - Hàng chờ duyệt phân trang (chỉ lấy các hồ sơ đang ở trạng thái Chờ duyệt - PENDING).
 * - Xem chi tiết đầy đủ hồ sơ ứng viên.
 * - Duyệt (APPROVED -> Công khai) hoặc Từ chối (REJECTED -> bắt buộc ghi lý do).
 * - Lưu đầy đủ lịch sử duyệt (ai duyệt, lúc nào, kết quả, lý do) và hiển thị lý do từ chối cho sinh viên.
 */
@Service
public class AdminReviewService {

    private static final Logger log = LoggerFactory.getLogger(AdminReviewService.class);
    public static final int MIN_REJECTION_REASON_LENGTH = 5;

    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final ProfileReviewLogRepository reviewLogRepository;
    private final ProfileWorkflowService profileWorkflowService;
    private final ProfilePreviewService profilePreviewService;
    private final NotificationService notificationService;

    public AdminReviewService(
            ProfileRepository profileRepository,
            UserRepository userRepository,
            ProfileReviewLogRepository reviewLogRepository,
            ProfileWorkflowService profileWorkflowService,
            ProfilePreviewService profilePreviewService) {
        this(profileRepository, userRepository, reviewLogRepository, profileWorkflowService, profilePreviewService, null);
    }

    @Autowired
    public AdminReviewService(
            ProfileRepository profileRepository,
            UserRepository userRepository,
            ProfileReviewLogRepository reviewLogRepository,
            ProfileWorkflowService profileWorkflowService,
            ProfilePreviewService profilePreviewService,
            NotificationService notificationService) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.profileWorkflowService = profileWorkflowService;
        this.profilePreviewService = profilePreviewService;
        this.notificationService = notificationService;
    }

    /**
     * Lấy danh sách Hàng chờ duyệt (PENDING) có phân trang, ưu tiên hồ sơ gửi sớm duyệt trước (FIFO).
     */
    @Transactional(readOnly = true)
    public Page<Profile> getPendingQueue(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(50, size));
        Pageable pageable = PageRequest.of(safePage, safeSize);
        return profileRepository.findByApprovalStatusOrderBySubmittedAtAscIdAsc(
                ProfileApprovalStatus.PENDING.name(), pageable);
    }

    @Transactional(readOnly = true)
    public long countPendingProfiles() {
        return profileRepository.countByApprovalStatus(ProfileApprovalStatus.PENDING.name());
    }

    @Transactional(readOnly = true)
    public Map<Long, User> getUserMapForProfiles(List<Profile> profiles) {
        Map<Long, User> map = new HashMap<>();
        if (profiles == null || profiles.isEmpty()) {
            return map;
        }
        List<Long> userIds = profiles.stream().map(Profile::getUserId).distinct().toList();
        for (User u : userRepository.findAllById(userIds)) {
            map.put(u.getId(), u);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Profile getProfileById(Long profileId) {
        return profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ sinh viên", profileId));
    }

    @Transactional(readOnly = true)
    public Optional<User> getProfileOwner(Profile profile) {
        if (profile == null || profile.getUserId() == null) {
            return Optional.empty();
        }
        return userRepository.findById(profile.getUserId());
    }

    @Transactional(readOnly = true)
    public ProfilePreviewDto getFullProfilePreview(Long profileId) {
        return profilePreviewService.getProfilePreviewById(profileId);
    }

    @Transactional(readOnly = true)
    public List<ProfileReviewLog> listReviewHistory(Long profileId) {
        if (profileId == null) {
            return List.of();
        }
        return reviewLogRepository.findByProfileIdOrderByReviewedAtDescIdDesc(profileId);
    }

    @Transactional(readOnly = true)
    public List<ProfileReviewLog> listRecentReviewLogs() {
        return reviewLogRepository.findTop20ByOrderByReviewedAtDescIdDesc();
    }

    /**
     * Admin DUYỆT hồ sơ (PENDING -> APPROVED / Công khai) và lưu lịch sử duyệt.
     */
    @Transactional
    public ProfileReviewLog approveProfile(Long profileId, String adminEmail, String note) {
        Profile profile = getProfileById(profileId);
        ProfileApprovalStatus currentStatus = ProfileApprovalStatus.fromCode(profile.getApprovalStatus());
        profileWorkflowService.validateTransition(currentStatus, ProfileApprovalStatus.APPROVED);

        User admin = userRepository.findByEmailIgnoreCase(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản Quản trị viên: " + adminEmail));

        LocalDateTime now = LocalDateTime.now();
        String cleanNote = (note != null && !note.isBlank())
                ? note.trim()
                : "Hồ sơ đầy đủ thông tin, đạt yêu cầu công khai cho Đối tác.";

        profile.setApprovalStatus(ProfileApprovalStatus.APPROVED.name());
        profile.setVisibility("PUBLIC");
        profile.setOpenToWork(true);
        profile.setApprovedAt(now);
        profile.setRejectionReason(null);
        profile.setUpdatedAt(now);
        profileRepository.save(profile);

        ProfileReviewLog reviewLog = new ProfileReviewLog();
        reviewLog.setProfileId(profile.getId());
        reviewLog.setReviewerId(admin.getId());
        reviewLog.setReviewerName(admin.getFullName());
        reviewLog.setReviewerEmail(admin.getEmail());
        reviewLog.setDecision(ProfileApprovalStatus.APPROVED.name());
        reviewLog.setReason(cleanNote);
        reviewLog.setReviewedAt(now);

        ProfileReviewLog savedLog = reviewLogRepository.save(reviewLog);
        if (notificationService != null) {
            notificationService.createNotification(
                    profile.getUserId(),
                    NotificationType.PROFILE_APPROVED,
                    "Hồ sơ của bạn đã được duyệt Công khai",
                    "Quản trị viên đã phê duyệt hồ sơ của bạn. Hồ sơ hiện đã hiển thị với các Đối tác tuyển dụng.",
                    "/me/profile");
        }
        log.info("[T4E7AAF - ADMIN DUYỆT] Admin [{}] đã DUYỆT hồ sơ #{} lúc {}.",
                admin.getEmail(), profile.getId(), now);
        return savedLog;
    }

    /**
     * Admin TỪ CHỐI hồ sơ (PENDING -> REJECTED / Bị từ chối) — BẮT BUỘC ghi lý do từ chối.
     * Lưu lý do lên Profile (để sinh viên thấy ngay trên /me/profile) và lưu lịch sử duyệt.
     */
    @Transactional
    public ProfileReviewLog rejectProfile(Long profileId, String adminEmail, String reason) {
        String cleanReason = reason != null ? reason.trim() : "";
        if (cleanReason.length() < MIN_REJECTION_REASON_LENGTH) {
            throw new BusinessException(
                    "Bắt buộc nhập lý do từ chối (tối thiểu " + MIN_REJECTION_REASON_LENGTH + " ký tự) để sinh viên biết cần sửa nội dung nào!",
                    "/admin/reviews/" + profileId);
        }

        Profile profile = getProfileById(profileId);
        ProfileApprovalStatus currentStatus = ProfileApprovalStatus.fromCode(profile.getApprovalStatus());
        profileWorkflowService.validateTransition(currentStatus, ProfileApprovalStatus.REJECTED);

        User admin = userRepository.findByEmailIgnoreCase(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản Quản trị viên: " + adminEmail));

        LocalDateTime now = LocalDateTime.now();
        profile.setApprovalStatus(ProfileApprovalStatus.REJECTED.name());
        profile.setVisibility("PRIVATE");
        profile.setOpenToWork(false);
        profile.setRejectionReason(cleanReason);
        profile.setUpdatedAt(now);
        profileRepository.save(profile);

        ProfileReviewLog reviewLog = new ProfileReviewLog();
        reviewLog.setProfileId(profile.getId());
        reviewLog.setReviewerId(admin.getId());
        reviewLog.setReviewerName(admin.getFullName());
        reviewLog.setReviewerEmail(admin.getEmail());
        reviewLog.setDecision(ProfileApprovalStatus.REJECTED.name());
        reviewLog.setReason(cleanReason);
        reviewLog.setReviewedAt(now);

        ProfileReviewLog savedLog = reviewLogRepository.save(reviewLog);
        if (notificationService != null) {
            notificationService.createNotification(
                    profile.getUserId(),
                    NotificationType.PROFILE_REJECTED,
                    "Hồ sơ của bạn đã bị từ chối",
                    "Lý do từ chối: " + cleanReason + ". Hãy chỉnh sửa và gửi duyệt lại.",
                    "/me/profile");
        }
        log.info("[T4E7AAF - ADMIN TỪ CHỐI] Admin [{}] đã TỪ CHỐI hồ sơ #{} lúc {}. Lý do: {}",
                admin.getEmail(), profile.getId(), now, cleanReason);
        return savedLog;
    }
}
