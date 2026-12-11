package com.talentlink.talentlink.service;

import com.talentlink.talentlink.dto.InterviewWorkflowViewDto;
import com.talentlink.talentlink.entity.InterviewMode;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.NotificationType;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ForbiddenOperationException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
 * Dịch vụ xử lý luồng trạng thái Yêu cầu phỏng vấn giữa Admin và Sinh viên (Task T4E7AB5):
 * - Luồng trạng thái chuẩn:
 *     PENDING (Đã gửi) -> FORWARDED (Admin chuyển cho sinh viên) -> ACCEPTED (Chấp nhận & chốt lịch hẹn) / DECLINED (Từ chối bắt buộc có lý do)
 * - Admin có thể hủy (CANCELLED) khi cần ở các trạng thái đang xử lý (PENDING / FORWARDED / ACCEPTED).
 * - Cô lập dữ liệu chặt chẽ: mỗi bên chỉ thấy và chỉ thao tác yêu cầu liên quan đến mình.
 */
@Service
public class InterviewWorkflowService {

    public static final int DEFAULT_PAGE_SIZE = 8;
    private static final DateTimeFormatter SCHEDULE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final InterviewRequestRepository interviewRequestRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final AvatarService avatarService;
    private final NotificationService notificationService;
    private final EmailNotificationService emailNotificationService;

    public InterviewWorkflowService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            AvatarService avatarService) {
        this(interviewRequestRepository, userRepository, profileRepository, avatarService, null, null);
    }

    public InterviewWorkflowService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            AvatarService avatarService,
            NotificationService notificationService) {
        this(interviewRequestRepository, userRepository, profileRepository, avatarService, notificationService, null);
    }

    @Autowired
    public InterviewWorkflowService(
            InterviewRequestRepository interviewRequestRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            AvatarService avatarService,
            NotificationService notificationService,
            EmailNotificationService emailNotificationService) {
        this.interviewRequestRepository = interviewRequestRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.avatarService = avatarService;
        this.notificationService = notificationService;
        this.emailNotificationService = emailNotificationService;
    }

    // =========================================================================
    // ADMIN: XEM TOÀN BỘ, CHUYỂN CHO SINH VIÊN (PENDING -> FORWARDED), HỦY KHI CẦN
    // =========================================================================

    @Transactional(readOnly = true)
    public Page<InterviewWorkflowViewDto> listAllForAdmin(String statusFilter, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0 || size > 30) ? DEFAULT_PAGE_SIZE : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);

        String normalized = normalizeStatusFilter(statusFilter);
        Page<InterviewRequest> reqPage = (normalized == null)
                ? interviewRequestRepository.findAllByOrderByCreatedAtDescIdDesc(pageable)
                : interviewRequestRepository.findByStatusOrderByCreatedAtDescIdDesc(normalized, pageable);

        return mapPageToViewDtos(reqPage, pageable);
    }

    @Transactional(readOnly = true)
    public long countAllForAdmin() {
        return interviewRequestRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByStatusForAdmin(InterviewStatus status) {
        return status == null ? 0L : interviewRequestRepository.countByStatus(status.name());
    }

    /**
     * Admin chuyển yêu cầu phỏng vấn từ [Đã gửi (PENDING)] -> [Đã chuyển cho sinh viên (FORWARDED)].
     */
    @Transactional
    public InterviewRequest forwardToStudent(String adminEmail, Long requestId, String adminNote) {
        User admin = requireUserByEmail(adminEmail, "Quản trị viên");
        InterviewRequest request = interviewRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phỏng vấn", requestId));

        InterviewStatus currentStatus = InterviewStatus.fromCode(request.getStatus());
        if (!currentStatus.canAdminForward()) {
            throw new BusinessException(
                    "Chỉ có thể chuyển yêu cầu phỏng vấn ở trạng thái [Đã gửi (PENDING)]. Trạng thái hiện tại: "
                            + currentStatus.getLabel());
        }

        LocalDateTime now = LocalDateTime.now();
        request.setStatus(InterviewStatus.FORWARDED.name());
        request.setForwardedByAdminId(admin.getId());
        request.setForwardedByAdminName(
                admin.getFullName() != null && !admin.getFullName().isBlank() ? admin.getFullName().trim() : admin.getEmail());
        request.setForwardedAt(now);
        if (adminNote != null && !adminNote.trim().isEmpty()) {
            request.setAdminNote(adminNote.trim());
        }
        request.setUpdatedAt(now);
        InterviewRequest saved = interviewRequestRepository.save(request);

        if ((notificationService != null || emailNotificationService != null) && request.getProfileId() != null) {
            profileRepository.findById(request.getProfileId()).ifPresent(profile -> {
                String company = request.getCompanyName() != null ? request.getCompanyName() : "Đối tác tuyển dụng";
                if (notificationService != null) {
                    notificationService.createNotification(
                            profile.getUserId(),
                            NotificationType.INTERVIEW_FORWARDED,
                            "Bạn có lời mời phỏng vấn mới từ " + company,
                            "Vị trí [" + request.getPositionTitle() + "] — Vui lòng xem chi tiết và xác nhận lịch hẹn hoặc phản hồi.",
                            "/me/interviews?status=FORWARDED");
                }
                if (emailNotificationService != null && profile.getUserId() != null) {
                    userRepository.findById(profile.getUserId()).ifPresent(studentUser ->
                            emailNotificationService.sendInterviewNotificationEmail(
                                    studentUser.getEmail(),
                                    studentUser.getFullName(),
                                    "[TalentLink] Lời mời phỏng vấn mới từ " + company,
                                    "Đã chuyển cho sinh viên",
                                    "Bạn nhận được lời mời phỏng vấn mới",
                                    "Quản trị viên đã chuyển lời mời phỏng vấn từ " + company
                                            + " cho vị trí [" + request.getPositionTitle()
                                            + "]. Vui lòng đăng nhập TalentLink để chấp nhận (chốt lịch hẹn) hoặc phản hồi.",
                                    company,
                                    request.getPositionTitle(),
                                    request.getInterviewMode(),
                                    request.getProposedTime(),
                                    request.getAdminNote() != null ? request.getAdminNote() : request.getNote(),
                                    "/me/interviews?status=FORWARDED"));
                }
            });
        }
        return saved;
    }

    /**
     * Admin hủy yêu cầu phỏng vấn khi cần (áp dụng cho PENDING / FORWARDED / ACCEPTED).
     */
    @Transactional
    public InterviewRequest cancelByAdmin(String adminEmail, Long requestId, String cancelReason) {
        User admin = requireUserByEmail(adminEmail, "Quản trị viên");
        InterviewRequest request = interviewRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phỏng vấn", requestId));

        InterviewStatus currentStatus = InterviewStatus.fromCode(request.getStatus());
        if (!currentStatus.canAdminCancel()) {
            throw new BusinessException(
                    "Không thể hủy yêu cầu phỏng vấn ở trạng thái [" + currentStatus.getLabel() + "].");
        }

        LocalDateTime now = LocalDateTime.now();
        request.setStatus(InterviewStatus.CANCELLED.name());
        request.setCancelledByRole("ADMIN");
        request.setCancelledAt(now);
        String reason = (cancelReason != null && !cancelReason.trim().isEmpty())
                ? cancelReason.trim()
                : "Quản trị viên (" + (admin.getFullName() != null ? admin.getFullName() : admin.getEmail()) + ") đã hủy yêu cầu.";
        request.setAdminNote(reason);
        request.setUpdatedAt(now);
        InterviewRequest saved = interviewRequestRepository.save(request);

        if (notificationService != null) {
            notificationService.createNotification(
                    request.getPartnerUserId(),
                    NotificationType.INTERVIEW_CANCELLED,
                    "Yêu cầu phỏng vấn vị trí [" + request.getPositionTitle() + "] đã bị hủy",
                    "Quản trị viên đã hủy yêu cầu. Lý do: " + reason,
                    "/partner/interviews?status=CANCELLED");
            if ((currentStatus == InterviewStatus.FORWARDED || currentStatus == InterviewStatus.ACCEPTED)
                    && request.getProfileId() != null) {
                profileRepository.findById(request.getProfileId()).ifPresent(profile ->
                        notificationService.createNotification(
                                profile.getUserId(),
                                NotificationType.INTERVIEW_CANCELLED,
                                "Lịch phỏng vấn vị trí [" + request.getPositionTitle() + "] đã bị hủy",
                                "Quản trị viên đã hủy yêu cầu phỏng vấn. Lý do: " + reason,
                                "/me/interviews"));
            }
        }
        if (emailNotificationService != null) {
            String company = request.getCompanyName() != null ? request.getCompanyName() : "Đối tác tuyển dụng";
            if (request.getPartnerUserId() != null) {
                userRepository.findById(request.getPartnerUserId()).ifPresent(partnerUser ->
                        emailNotificationService.sendInterviewNotificationEmail(
                                partnerUser.getEmail(),
                                partnerUser.getFullName(),
                                "[TalentLink] Yêu cầu phỏng vấn vị trí [" + request.getPositionTitle() + "] đã bị hủy",
                                "Đã hủy",
                                "Yêu cầu phỏng vấn đã bị hủy",
                                "Quản trị viên đã hủy yêu cầu phỏng vấn cho vị trí [" + request.getPositionTitle() + "].",
                                company,
                                request.getPositionTitle(),
                                request.getInterviewMode(),
                                request.getScheduledAt() != null ? request.getScheduledAt() : request.getProposedTime(),
                                reason,
                                "/partner/interviews?status=CANCELLED"));
            }
            if ((currentStatus == InterviewStatus.FORWARDED || currentStatus == InterviewStatus.ACCEPTED)
                    && request.getProfileId() != null) {
                profileRepository.findById(request.getProfileId())
                        .map(Profile::getUserId)
                        .flatMap(userRepository::findById)
                        .ifPresent(studentUser ->
                                emailNotificationService.sendInterviewNotificationEmail(
                                        studentUser.getEmail(),
                                        studentUser.getFullName(),
                                        "[TalentLink] Lịch phỏng vấn vị trí [" + request.getPositionTitle() + "] đã bị hủy",
                                        "Đã hủy",
                                        "Lịch phỏng vấn đã bị hủy",
                                        "Quản trị viên đã hủy yêu cầu phỏng vấn từ " + company + ".",
                                        company,
                                        request.getPositionTitle(),
                                        request.getInterviewMode(),
                                        request.getScheduledAt() != null ? request.getScheduledAt() : request.getProposedTime(),
                                        reason,
                                        "/me/interviews"));
            }
        }
        return saved;
    }

    // =========================================================================
    // STUDENT: CHỈ THẤY YÊU CẦU CỦA MÌNH ĐÃ ĐƯỢC ADMIN CHUYỂN -> CHẤP NHẬN (CHỐT LỊCH) / TỪ CHỐI (CÓ LÝ DO)
    // =========================================================================

    @Transactional(readOnly = true)
    public Page<InterviewWorkflowViewDto> listForStudent(
            String studentEmail, String statusFilter, int page, int size) {

        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0 || size > 30) ? DEFAULT_PAGE_SIZE : size;
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Optional<Profile> profileOpt = findStudentProfile(studentEmail);
        if (profileOpt.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        Long profileId = profileOpt.get().getId();
        String normalized = normalizeStudentStatusFilter(statusFilter);
        Page<InterviewRequest> reqPage = (normalized == null)
                ? interviewRequestRepository.findByProfileIdAndStatusInOrderByUpdatedAtDescIdDesc(
                        profileId, InterviewStatus.STUDENT_VISIBLE_STATUS_CODES, pageable)
                : interviewRequestRepository.findByProfileIdAndStatusOrderByUpdatedAtDescIdDesc(
                        profileId, normalized, pageable);

        return mapPageToViewDtos(reqPage, pageable);
    }

    @Transactional(readOnly = true)
    public long countVisibleForStudent(String studentEmail) {
        return findStudentProfile(studentEmail)
                .map(profile -> interviewRequestRepository.countByProfileIdAndStatusIn(
                        profile.getId(), InterviewStatus.STUDENT_VISIBLE_STATUS_CODES))
                .orElse(0L);
    }

    @Transactional(readOnly = true)
    public long countForStudentByStatus(String studentEmail, InterviewStatus status) {
        if (status == null || !InterviewStatus.STUDENT_VISIBLE_STATUS_CODES.contains(status.name())) {
            return 0L;
        }
        return findStudentProfile(studentEmail)
                .map(profile -> interviewRequestRepository.countByProfileIdAndStatus(profile.getId(), status.name()))
                .orElse(0L);
    }

    /**
     * Sinh viên chấp nhận yêu cầu phỏng vấn (FORWARDED -> ACCEPTED) và tự động CHỐT LỊCH HẸN (scheduledAt = proposedTime).
     */
    @Transactional
    public InterviewRequest acceptByStudent(String studentEmail, Long requestId, String responseNote) {
        Profile studentProfile = requireStudentProfile(studentEmail);
        InterviewRequest request = interviewRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phỏng vấn", requestId));

        if (!studentProfile.getId().equals(request.getProfileId())) {
            throw new ForbiddenOperationException("Bạn không có quyền phản hồi yêu cầu phỏng vấn của sinh viên khác!");
        }

        InterviewStatus currentStatus = InterviewStatus.fromCode(request.getStatus());
        if (!currentStatus.canStudentRespond()) {
            throw new BusinessException(
                    "Chỉ có thể chấp nhận yêu cầu phỏng vấn đã được Quản trị viên chuyển cho bạn (FORWARDED). Trạng thái hiện tại: "
                            + currentStatus.getLabel());
        }

        LocalDateTime now = LocalDateTime.now();
        request.setStatus(InterviewStatus.ACCEPTED.name());
        // Sinh viên chấp nhận -> tự động chốt lịch hẹn theo thời gian đề xuất
        request.setScheduledAt(request.getProposedTime());
        request.setRespondedAt(now);
        if (responseNote != null && !responseNote.trim().isEmpty()) {
            request.setStudentResponseNote(responseNote.trim());
        } else {
            request.setStudentResponseNote("Ứng viên đã xác nhận tham gia và chốt lịch hẹn phỏng vấn.");
        }
        request.setUpdatedAt(now);
        InterviewRequest saved = interviewRequestRepository.save(request);

        if (notificationService != null) {
            String scheduleText = request.getScheduledAt() != null
                    ? request.getScheduledAt().format(SCHEDULE_FMT)
                    : "";
            notificationService.createNotification(
                    request.getPartnerUserId(),
                    NotificationType.INTERVIEW_ACCEPTED,
                    "Ứng viên đã chấp nhận & chốt lịch hẹn phỏng vấn",
                    "Ứng viên đã chấp nhận vị trí [" + request.getPositionTitle()
                            + "] và chốt lịch hẹn vào lúc " + scheduleText + ".",
                    "/partner/interviews?status=ACCEPTED");
        }
        if (emailNotificationService != null && request.getPartnerUserId() != null) {
            String company = request.getCompanyName() != null ? request.getCompanyName() : "Đối tác tuyển dụng";
            String scheduleText = request.getScheduledAt() != null
                    ? request.getScheduledAt().format(SCHEDULE_FMT)
                    : "";
            userRepository.findById(request.getPartnerUserId()).ifPresent(partnerUser ->
                    emailNotificationService.sendInterviewNotificationEmail(
                            partnerUser.getEmail(),
                            partnerUser.getFullName(),
                            "[TalentLink] Ứng viên đã chấp nhận & chốt lịch hẹn phỏng vấn",
                            "Đã chấp nhận (Chốt lịch hẹn)",
                            "Lịch hẹn phỏng vấn đã được xác nhận",
                            "Ứng viên đã chấp nhận lời mời phỏng vấn cho vị trí [" + request.getPositionTitle()
                                    + "] và chốt lịch hẹn vào lúc " + scheduleText + ".",
                            company,
                            request.getPositionTitle(),
                            request.getInterviewMode(),
                            request.getScheduledAt(),
                            request.getStudentResponseNote(),
                            "/partner/interviews?status=ACCEPTED"));
        }
        return saved;
    }

    /**
     * Sinh viên từ chối yêu cầu phỏng vấn (FORWARDED -> DECLINED), BẮT BUỘC phải ghi lý do.
     */
    @Transactional
    public InterviewRequest declineByStudent(String studentEmail, Long requestId, String declineReason) {
        Profile studentProfile = requireStudentProfile(studentEmail);
        InterviewRequest request = interviewRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phỏng vấn", requestId));

        if (!studentProfile.getId().equals(request.getProfileId())) {
            throw new ForbiddenOperationException("Bạn không có quyền phản hồi yêu cầu phỏng vấn của sinh viên khác!");
        }

        InterviewStatus currentStatus = InterviewStatus.fromCode(request.getStatus());
        if (!currentStatus.canStudentRespond()) {
            throw new BusinessException(
                    "Chỉ có thể từ chối yêu cầu phỏng vấn đã được Quản trị viên chuyển cho bạn (FORWARDED). Trạng thái hiện tại: "
                            + currentStatus.getLabel());
        }

        if (declineReason == null || declineReason.trim().isEmpty()) {
            throw new BusinessException("Vui lòng nhập lý do từ chối yêu cầu phỏng vấn!");
        }

        LocalDateTime now = LocalDateTime.now();
        request.setStatus(InterviewStatus.DECLINED.name());
        request.setScheduledAt(null);
        request.setStudentResponseNote(declineReason.trim());
        request.setRespondedAt(now);
        request.setUpdatedAt(now);
        InterviewRequest saved = interviewRequestRepository.save(request);

        if (notificationService != null) {
            notificationService.createNotification(
                    request.getPartnerUserId(),
                    NotificationType.INTERVIEW_DECLINED,
                    "Ứng viên đã từ chối yêu cầu phỏng vấn",
                    "Ứng viên đã từ chối vị trí [" + request.getPositionTitle()
                            + "]. Lý do: " + declineReason.trim(),
                    "/partner/interviews?status=DECLINED");
        }
        if (emailNotificationService != null && request.getPartnerUserId() != null) {
            String company = request.getCompanyName() != null ? request.getCompanyName() : "Đối tác tuyển dụng";
            userRepository.findById(request.getPartnerUserId()).ifPresent(partnerUser ->
                    emailNotificationService.sendInterviewNotificationEmail(
                            partnerUser.getEmail(),
                            partnerUser.getFullName(),
                            "[TalentLink] Ứng viên đã từ chối yêu cầu phỏng vấn",
                            "Đã từ chối",
                            "Ứng viên đã từ chối lời mời phỏng vấn",
                            "Ứng viên đã từ chối yêu cầu phỏng vấn cho vị trí [" + request.getPositionTitle() + "].",
                            company,
                            request.getPositionTitle(),
                            request.getInterviewMode(),
                            request.getProposedTime(),
                            declineReason.trim(),
                            "/partner/interviews?status=DECLINED"));
        }
        return saved;
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private Page<InterviewWorkflowViewDto> mapPageToViewDtos(Page<InterviewRequest> reqPage, Pageable pageable) {
        List<InterviewRequest> requests = reqPage.getContent();
        if (requests.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, reqPage.getTotalElements());
        }

        List<Long> profileIds = requests.stream().map(InterviewRequest::getProfileId).distinct().toList();
        Map<Long, Profile> profileMap = profileRepository.findAllById(profileIds).stream()
                .collect(Collectors.toMap(Profile::getId, Function.identity()));

        Set<Long> userIds = new HashSet<>();
        requests.forEach(r -> userIds.add(r.getPartnerUserId()));
        profileMap.values().forEach(p -> userIds.add(p.getUserId()));

        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        List<InterviewWorkflowViewDto> dtos = new ArrayList<>();
        for (InterviewRequest req : requests) {
            Profile profile = profileMap.get(req.getProfileId());
            User student = profile != null ? userMap.get(profile.getUserId()) : null;
            User partner = userMap.get(req.getPartnerUserId());

            String candidateName = (student != null && student.getFullName() != null && !student.getFullName().isBlank())
                    ? student.getFullName()
                    : "Ứng viên #" + req.getProfileId();
            String partnerName = (partner != null && partner.getFullName() != null && !partner.getFullName().isBlank())
                    ? partner.getFullName()
                    : "Đối tác #" + req.getPartnerUserId();
            String companyName = (req.getCompanyName() != null && !req.getCompanyName().isBlank())
                    ? req.getCompanyName()
                    : partnerName;

            InterviewStatus status = InterviewStatus.fromCode(req.getStatus());
            InterviewMode mode = InterviewMode.fromCode(req.getInterviewMode());
            String modeLabel = mode != null ? mode.getLabel() : req.getInterviewMode();

            dtos.add(new InterviewWorkflowViewDto(
                    req.getId(),
                    req.getProfileId(),
                    companyName,
                    partnerName,
                    candidateName,
                    profile != null ? profile.getAvatarUrl() : null,
                    avatarService.extractInitialFromName(candidateName),
                    profile != null ? profile.getHeadline() : null,
                    req.getPositionTitle(),
                    req.getInterviewMode(),
                    modeLabel,
                    req.getProposedTime(),
                    req.getScheduledAt(),
                    req.getNote(),
                    req.getAdminNote(),
                    req.getStudentResponseNote(),
                    status.name(),
                    status.getLabel(),
                    status.getBadgeClass(),
                    req.getForwardedByAdminName(),
                    req.getForwardedAt(),
                    req.getRespondedAt(),
                    req.getCancelledByRole(),
                    req.getCreatedAt()
            ));
        }

        return new PageImpl<>(dtos, pageable, reqPage.getTotalElements());
    }

    private User requireUserByEmail(String email, String roleLabel) {
        if (email == null || email.isBlank()) {
            throw new ResourceNotFoundException(roleLabel, "trống");
        }
        return userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException(roleLabel, email));
    }

    private Optional<Profile> findStudentProfile(String studentEmail) {
        if (studentEmail == null || studentEmail.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(studentEmail.trim())
                .flatMap(user -> profileRepository.findByUserId(user.getId()));
    }

    private Profile requireStudentProfile(String studentEmail) {
        User student = requireUserByEmail(studentEmail, "Sinh viên");
        return profileRepository.findByUserId(student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ sinh viên", student.getId()));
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

    private String normalizeStudentStatusFilter(String statusFilter) {
        String normalized = normalizeStatusFilter(statusFilter);
        if (normalized == null || !InterviewStatus.STUDENT_VISIBLE_STATUS_CODES.contains(normalized)) {
            return null;
        }
        return normalized;
    }
}
