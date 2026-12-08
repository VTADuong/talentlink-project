package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.InterviewRequest;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository thao tác bảng interview_requests (Task T4E7AB4).
 */
@Repository
public interface InterviewRequestRepository extends JpaRepository<InterviewRequest, Long> {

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
}
