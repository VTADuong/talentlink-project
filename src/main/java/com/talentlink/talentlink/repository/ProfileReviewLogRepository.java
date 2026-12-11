package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.ProfileReviewLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProfileReviewLogRepository extends JpaRepository<ProfileReviewLog, Long> {

    List<ProfileReviewLog> findByProfileIdOrderByReviewedAtDescIdDesc(Long profileId);

    Optional<ProfileReviewLog> findFirstByProfileIdAndDecisionOrderByReviewedAtDescIdDesc(Long profileId, String decision);

    List<ProfileReviewLog> findTop20ByOrderByReviewedAtDescIdDesc();
}
