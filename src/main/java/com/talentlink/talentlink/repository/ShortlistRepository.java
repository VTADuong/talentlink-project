package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.ShortlistItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository thao tác bảng shortlists (Task T4E7AB3):
 * - Kiểm tra trùng lặp (partnerUserId + profileId).
 * - Phân trang danh sách Shortlist của tôi cho từng Đối tác.
 */
@Repository
public interface ShortlistRepository extends JpaRepository<ShortlistItem, Long> {

    boolean existsByPartnerUserIdAndProfileId(Long partnerUserId, Long profileId);

    Optional<ShortlistItem> findByPartnerUserIdAndProfileId(Long partnerUserId, Long profileId);

    Page<ShortlistItem> findByPartnerUserIdOrderByCreatedAtDescIdDesc(Long partnerUserId, Pageable pageable);

    List<ShortlistItem> findByPartnerUserIdAndProfileIdIn(Long partnerUserId, Collection<Long> profileIds);

    long countByPartnerUserId(Long partnerUserId);
}
