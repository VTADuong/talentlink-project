package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.ProfileSkill;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProfileSkillRepository extends JpaRepository<ProfileSkill, Long> {

    long countBySkillId(Long skillId);

    boolean existsBySkillId(Long skillId);

    List<ProfileSkill> findByProfileId(Long profileId);

    List<ProfileSkill> findByProfileIdIn(Collection<Long> profileIds);

    boolean existsByProfileIdAndSkillId(Long profileId, Long skillId);

    Optional<ProfileSkill> findByProfileIdAndSkillId(Long profileId, Long skillId);
}
