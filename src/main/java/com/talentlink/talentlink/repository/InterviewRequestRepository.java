package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.InterviewRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repository thao tác bảng interview_requests (Task T4E7AB4 & T4E7AB5):
 * - Truy vấn cô lập theo từng vai trò (Đối tác chỉ thấy yêu cầu của mình, Sinh viên chỉ thấy yêu cầu của hồ sơ mình đã được chuyển, Admin thấy toàn hệ thống).
 */
@Repository
public interface InterviewRequestRepository extends JpaRepository<InterviewRequest, Long> {

    // ===== PARTNER =====
    boolean existsByPartnerUserIdAndProfileIdAndStatusIn(
            Long partnerUserId, Long profileId, Collection<String> statuses);

    Optional<InterviewRequest> findFirstByPartnerUserIdAndProfileIdAndStatusInOrderByCreatedAtDesc(
            Long partnerUserId, Long profileId, Collection<String> statuses);

    Page<InterviewRequest> findByPartnerUserIdOrderByCreatedAtDescIdDesc(
            Long partnerUserId, Pageable pageable);

    Page<InterviewRequest> findByPartnerUserIdAndStatusOrderByCreatedAtDescIdDesc(
            Long partnerUserId, String status, Pageable pageable);

    long countByPartnerUserId(Long partnerUserId);

    long countByPartnerUserIdAndStatus(Long partnerUserId, String status);

    // ===== ADMIN =====
    Page<InterviewRequest> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    Page<InterviewRequest> findByStatusOrderByCreatedAtDescIdDesc(String status, Pageable pageable);

    long countByStatus(String status);

    /**
     * Truy vấn gộp (GROUP BY) đếm số yêu cầu phỏng vấn theo từng trạng thái — không tải bản ghi lên bộ nhớ (Task T4E7AB7).
     */
    @Query("SELECT ir.status, COUNT(ir) FROM InterviewRequest ir GROUP BY ir.status")
    List<Object[]> countInterviewsGroupedByStatus();

    // ===== STUDENT =====
    Page<InterviewRequest> findByProfileIdAndStatusInOrderByUpdatedAtDescIdDesc(
            Long profileId, Collection<String> statuses, Pageable pageable);

    Page<InterviewRequest> findByProfileIdAndStatusOrderByUpdatedAtDescIdDesc(
            Long profileId, String status, Pageable pageable);

    long countByProfileIdAndStatusIn(Long profileId, Collection<String> statuses);

    long countByProfileIdAndStatus(Long profileId, String status);
}
