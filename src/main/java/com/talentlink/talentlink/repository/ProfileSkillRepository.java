package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.ProfileSkill;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ProfileSkillRepository extends JpaRepository<ProfileSkill, Long> {

    long countBySkillId(Long skillId);

    boolean existsBySkillId(Long skillId);

    List<ProfileSkill> findByProfileId(Long profileId);

    List<ProfileSkill> findByProfileIdIn(Collection<Long> profileIds);

    boolean existsByProfileIdAndSkillId(Long profileId, Long skillId);

    Optional<ProfileSkill> findByProfileIdAndSkillId(Long profileId, Long skillId);

    /**
     * Truy vấn gộp (GROUP BY + ORDER BY COUNT DESC + Pageable LIMIT 10) lấy Top 10 kỹ năng phổ biến nhất (Task T4E7AB7).
     */
    @Query("""
            SELECT s.name, COUNT(ps.id)
            FROM ProfileSkill ps
            JOIN ps.skill s
            GROUP BY s.id, s.name
            ORDER BY COUNT(ps.id) DESC, s.name ASC
            """)
    List<Object[]> findTopPopularSkills(Pageable pageable);
}
