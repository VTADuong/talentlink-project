package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.InterviewRequestFormDto;
import com.talentlink.talentlink.dto.PartnerInterviewViewDto;
import com.talentlink.talentlink.entity.Company;
import com.talentlink.talentlink.entity.InterviewMode;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.CompanyRepository;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý Yêu cầu phỏng vấn của Đối tác (Task T4E7AB4):
 * - Gửi yêu cầu phỏng vấn: vị trí, hình thức (ONLINE/OFFLINE), thời gian đề xuất (phải sau hiện tại), ghi chú.
 * - Chặn gửi mới khi đã có yêu cầu đang xử lý (PENDING / ACCEPTED) cho cùng ứng viên.
 * - Xem danh sách yêu cầu phỏng vấn của Đối tác kèm trạng thái và phân trang.
 */
@Service
public class PartnerInterviewService {

    public static final int DEFAULT_PAGE_SIZE = 8;

    private final InterviewRequestRepository interviewRequestRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final CompanyRepository companyRepository;
    private final AvatarService avatarService;
    private final NotificationService notificationService;
    private final EmailNotificationService emailNotificationService;

    public PartnerInterviewService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            CompanyRepository companyRepository,
            AvatarService avatarService) {
        this(interviewRequestRepository, userRepository, profileRepository, companyRepository, avatarService, null, null);
    }

    public PartnerInterviewService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            CompanyRepository companyRepository,
            AvatarService avatarService,
            NotificationService notificationService) {
        this(interviewRequestRepository, userRepository, profileRepository, companyRepository,
                avatarService, notificationService, null);
    }

    @Autowired
    public PartnerInterviewService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            CompanyRepository companyRepository,
            AvatarService avatarService,
            NotificationService notificationService,
            EmailNotificationService emailNotificationService) {
        this.interviewRequestRepository = interviewRequestRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.companyRepository = companyRepository;
        this.avatarService = avatarService;
        this.notificationService = notificationService;
        this.emailNotificationService = emailNotificationService;
    }

    /**
     * Đối tác gửi yêu cầu phỏng vấn mới tới 1 ứng viên Công khai.
     */
    @Transactional
    public InterviewRequest createInterviewRequest(
            String partnerEmail, Long profileId, InterviewRequestFormDto form) {

        User partner = requirePartner(partnerEmail);
        Profile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ ứng viên công khai", profileId));

        if (!isPublicApproved(profile)) {
            throw new ResourceNotFoundException("Hồ sơ ứng viên công khai", profileId);
        }

        if (form == null || form.getPositionTitle() == null || form.getPositionTitle().trim().isEmpty()) {
            throw new BusinessException("Vui lòng nhập vị trí tuyển dụng phỏng vấn.");
        }

        InterviewMode mode = InterviewMode.fromCode(form.getInterviewMode());
        if (mode == null) {
            throw new BusinessException("Hình thức phỏng vấn không hợp lệ (chỉ chấp nhận ONLINE hoặc OFFLINE).");
        }

        LocalDateTime now = LocalDateTime.now();
        if (form.getProposedTime() == null || !form.getProposedTime().isAfter(now)) {
            throw new BusinessException("Thời gian đề xuất phỏng vấn phải sau thời điểm hiện tại.");
        }

        // Chặn gửi mới khi đã có yêu cầu đang xử lý cho cùng ứng viên
        boolean hasActiveRequest = interviewRequestRepository.existsByPartnerUserIdAndProfileIdAndStatusIn(
                partner.getId(), profileId, InterviewStatus.ACTIVE_STATUS_CODES);
        if (hasActiveRequest) {
            throw new BusinessException(
                    "Bạn đã có yêu cầu phỏng vấn đang xử lý cho ứng viên này. "
                            + "Không thể gửi yêu cầu mới khi yêu cầu hiện tại chưa kết thúc hoặc chưa bị hủy!");
        }

        String companyName = companyRepository.findByUserId(partner.getId())
                .map(Company::getCompanyName)
                .filter(name -> name != null && !name.isBlank())
                .orElse(partner.getFullName());

        String cleanedNote = (form.getNote() != null && !form.getNote().trim().isEmpty())
                ? form.getNote().trim()
                : null;

        InterviewRequest request = new InterviewRequest();
        request.setPartnerUserId(partner.getId());
        request.setProfileId(profileId);
        request.setCompanyName(companyName);
        request.setPositionTitle(form.getPositionTitle().trim());
        request.setInterviewMode(mode.name());
        request.setProposedTime(form.getProposedTime());
        request.setNote(cleanedNote);
        request.setStatus(InterviewStatus.PENDING.name());
        request.setCreatedAt(now);
        request.setUpdatedAt(now);

        InterviewRequest saved = interviewRequestRepository.save(request);
        if (notificationService != null) {
            notificationService.notifyAllAdmins(
                    NotificationType.INTERVIEW_NEW,
                    "Yêu cầu phỏng vấn mới từ " + companyName,
                    "Đối tác " + companyName + " vừa gửi yêu cầu phỏng vấn cho vị trí ["
                            + request.getPositionTitle() + "]. Bấm để kiểm tra và chuyển cho sinh viên.",
                    "/admin/interviews?status=PENDING");
        }
        if (emailNotificationService != null) {
            List<User> admins = userRepository.findByRoleIgnoreCaseAndLockedFalse("ADMIN");
            for (User admin : admins) {
                emailNotificationService.sendInterviewNotificationEmail(
                        admin.getEmail(),
                        admin.getFullName(),
                        "[TalentLink] Yêu cầu phỏng vấn mới từ " + companyName,
                        "Đã gửi (Chờ điều phối)",
                        "Yêu cầu phỏng vấn mới cần điều phối",
                        "Đối tác " + companyName + " vừa gửi yêu cầu phỏng vấn cho vị trí ["
                                + request.getPositionTitle() + "]. Vui lòng kiểm tra và chuyển tiếp cho sinh viên.",
                        companyName,
                        request.getPositionTitle(),
                        request.getInterviewMode(),
                        request.getProposedTime(),
                        request.getNote(),
                        "/admin/interviews?status=PENDING");
            }
        }
        return saved;
    }

    /**
     * Tìm yêu cầu phỏng vấn đang xử lý (PENDING / ACCEPTED) giữa Đối tác và 1 ứng viên.
     */
    @Transactional(readOnly = true)
    public Optional<InterviewRequest> findActiveRequest(String partnerEmail, Long profileId) {
        if (partnerEmail == null || partnerEmail.isBlank() || profileId == null) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .flatMap(partner -> interviewRequestRepository
                        .findFirstByPartnerUserIdAndProfileIdAndStatusInOrderByCreatedAtDesc(
                                partner.getId(), profileId, InterviewStatus.ACTIVE_STATUS_CODES));
    }

    /**
     * Đối tác xem danh sách yêu cầu phỏng vấn của mình kèm trạng thái (hỗ trợ lọc trạng thái & phân trang).
     */
    @Transactional(readOnly = true)
    public Page<PartnerInterviewViewDto> listMyInterviewRequests(
            String partnerEmail, String statusFilter, int page, int size) {

        User partner = requirePartner(partnerEmail);
        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0 || size > 30) ? DEFAULT_PAGE_SIZE : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);

        String normalizedStatus = normalizeStatusFilter(statusFilter);
        Page<InterviewRequest> reqPage = (normalizedStatus == null)
                ? interviewRequestRepository.findByPartnerUserIdOrderByCreatedAtDescIdDesc(partner.getId(), pageable)
                : interviewRequestRepository.findByPartnerUserIdAndStatusOrderByCreatedAtDescIdDesc(
                        partner.getId(), normalizedStatus, pageable);

        List<InterviewRequest> requests = reqPage.getContent();
        if (requests.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, reqPage.getTotalElements());
        }

        List<Long> profileIds = requests.stream().map(InterviewRequest::getProfileId).distinct().toList();
        Map<Long, Profile> profileMap = profileRepository.findAllById(profileIds).stream()
                .collect(Collectors.toMap(Profile::getId, Function.identity()));

        List<Long> userIds = profileMap.values().stream().map(Profile::getUserId).distinct().toList();
        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        List<PartnerInterviewViewDto> views = new ArrayList<>();
        for (InterviewRequest req : requests) {
            Profile profile = profileMap.get(req.getProfileId());
            User student = profile != null ? userMap.get(profile.getUserId()) : null;
            String candidateName = (student != null && student.getFullName() != null && !student.getFullName().isBlank())
                    ? student.getFullName()
                    : "Ứng viên #" + req.getProfileId();

            InterviewStatus status = InterviewStatus.fromCode(req.getStatus());
            InterviewMode mode = InterviewMode.fromCode(req.getInterviewMode());
            String modeLabel = mode != null ? mode.getLabel() : req.getInterviewMode();

            views.add(new PartnerInterviewViewDto(
                    req.getId(),
                    req.getProfileId(),
                    candidateName,
                    profile != null ? profile.getAvatarUrl() : null,
                    avatarService.extractInitialFromName(candidateName),
                    profile != null ? profile.getHeadline() : null,
                    profile != null && isPublicApproved(profile),
                    req.getPositionTitle(),
                    req.getInterviewMode(),
                    modeLabel,
                    req.getProposedTime(),
                    req.getScheduledAt(),
                    req.getNote(),
                    req.getAdminNote(),
                    status.name(),
                    status.getLabel(),
                    status.getBadgeClass(),
                    req.getStudentResponseNote(),
                    req.getCreatedAt(),
                    req.getUpdatedAt()
            ));
        }

        return new PageImpl<>(views, pageable, reqPage.getTotalElements());
    }

    /**
     * Đối tác hủy yêu cầu phỏng vấn đang ở trạng thái Chờ phản hồi (PENDING) của chính mình.
     */
    @Transactional
    public InterviewRequest cancelMyPendingRequest(String partnerEmail, Long requestId) {
        User partner = requirePartner(partnerEmail);
        InterviewRequest request = interviewRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phỏng vấn", requestId));

        if (!partner.getId().equals(request.getPartnerUserId())) {
            throw new ForbiddenOperationException("Bạn không có quyền hủy yêu cầu phỏng vấn của Đối tác khác!");
        }
        if (!InterviewStatus.PENDING.name().equalsIgnoreCase(request.getStatus())) {
            throw new BusinessException("Chỉ có thể hủy yêu cầu phỏng vấn đang ở trạng thái [Đã gửi (Chờ chuyển)].");
        }

        LocalDateTime now = LocalDateTime.now();
        request.setStatus(InterviewStatus.CANCELLED.name());
        request.setCancelledByRole("PARTNER");
        request.setCancelledAt(now);
        request.setUpdatedAt(now);
        return interviewRequestRepository.save(request);
    }

    @Transactional(readOnly = true)
    public long countMyRequests(String partnerEmail) {
        if (partnerEmail == null || partnerEmail.isBlank()) {
            return 0L;
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .map(partner -> interviewRequestRepository.countByPartnerUserId(partner.getId()))
                .orElse(0L);
    }

    @Transactional(readOnly = true)
    public long countMyRequestsByStatus(String partnerEmail, InterviewStatus status) {
        if (partnerEmail == null || partnerEmail.isBlank() || status == null) {
            return 0L;
        }
        return userRepository.findByEmailIgnoreCase(partnerEmail.trim())
                .map(partner -> interviewRequestRepository.countByPartnerUserIdAndStatus(partner.getId(), status.name()))
                .orElse(0L);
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

    private String normalizeStatusFilter(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter.trim())) {
            return null;
        }
        for (InterviewStatus status : InterviewStatus.values()) {
            if (status.name().equalsIgnoreCase(statusFilter.trim())) {
                return status.name();
            }
        }
        return null;
    }
}
