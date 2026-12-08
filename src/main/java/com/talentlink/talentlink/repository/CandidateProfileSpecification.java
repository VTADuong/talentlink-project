package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileApprovalStatus;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Spring Data JPA Specification động cho Trang tìm ứng viên /partner/candidates (Task T4E7AB1):
 * - Bắt buộc chỉ lấy hồ sơ Công khai (approvalStatus = APPROVED, visibility = PUBLIC, openToWork = true, tài khoản không bị khóa).
 * - Lọc động theo từ khóa (họ tên, vị trí mong muốn), nơi làm việc, và một hoặc nhiều kỹ năng kèm mức tối thiểu (1–5).
 */
public final class CandidateProfileSpecification {

    private CandidateProfileSpecification() {
    }

    public static Specification<Profile> build(CandidateSearchFilterDto filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Join User để lọc theo họ tên và loại bỏ tài khoản bị khóa
            Join<Profile, User> userJoin = root.join("user", JoinType.INNER);

            // 1. Bắt buộc CHỈ hồ sơ Công khai & tài khoản chưa bị khóa
            predicates.add(cb.equal(root.get("approvalStatus"), ProfileApprovalStatus.APPROVED.name()));
            predicates.add(cb.equal(root.get("visibility"), "PUBLIC"));
            predicates.add(cb.isTrue(root.get("openToWork")));
            predicates.add(cb.isFalse(userJoin.get("locked")));

            if (filter != null) {
                // 2. Lọc theo từ khóa (họ tên HOẶC vị trí mong muốn)
                if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                    String pattern = "%" + filter.getKeyword().trim().toLowerCase(Locale.ROOT) + "%";
                    Predicate matchFullName = cb.like(cb.lower(userJoin.get("fullName")), pattern);
                    Predicate matchHeadline = cb.like(cb.lower(root.get("headline")), pattern);
                    predicates.add(cb.or(matchFullName, matchHeadline));
                }

                // 3. Lọc theo nơi làm việc mong muốn
                if (filter.getLocation() != null && !filter.getLocation().isBlank()) {
                    String locPattern = "%" + filter.getLocation().trim().toLowerCase(Locale.ROOT) + "%";
                    predicates.add(cb.like(cb.lower(root.get("location")), locPattern));
                }

                // 4. Lọc theo một hoặc nhiều kỹ năng kèm mức thành thạo tối thiểu (EXISTS subquery cho từng kỹ năng)
                List<Long> skillIds = filter.getSkillIds();
                int minLevel = filter.getMinLevel();
                if (skillIds != null && !skillIds.isEmpty() && query != null) {
                    for (Long skillId : skillIds) {
                        if (skillId == null) {
                            continue;
                        }
                        Subquery<Long> skillSubquery = query.subquery(Long.class);
                        Root<ProfileSkill> psRoot = skillSubquery.from(ProfileSkill.class);
                        skillSubquery.select(psRoot.get("id"))
                                .where(
                                        cb.equal(psRoot.get("profileId"), root.get("id")),
                                        cb.equal(psRoot.get("skillId"), skillId),
                                        cb.greaterThanOrEqualTo(psRoot.get("proficiencyLevel"), minLevel)
                                );
                        predicates.add(cb.exists(skillSubquery));
                    }
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
