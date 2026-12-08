package com.talentlink.talentlink.repository;

import com.talentlink.talentlink.entity.Profile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProfileRepository extends JpaRepository<Profile, Long>, JpaSpecificationExecutor<Profile> {

    Optional<Profile> findByUserId(Long userId);

    Page<Profile> findByApprovalStatusOrderBySubmittedAtAscIdAsc(String approvalStatus, Pageable pageable);

    long countByApprovalStatus(String approvalStatus);

    /**
     * Truy vấn gộp (GROUP BY) đếm số hồ sơ theo từng trạng thái duyệt — không tải bản ghi lên bộ nhớ (Task T4E7AB7).
     */
    @Query("SELECT p.approvalStatus, COUNT(p) FROM Profile p GROUP BY p.approvalStatus")
    List<Object[]> countProfilesGroupedByApprovalStatus();

    /**
     * Truy vấn gộp (LEFT JOIN FETCH + @EntityGraph) lấy toàn bộ dữ liệu Hồ sơ xem trước
     * (User, Học vấn, Kỹ năng + Danh mục Kỹ năng, Dự án, Chứng chỉ) trong DUY NHẤT 1 câu SQL,
     * đảm bảo tuyệt đối không xảy ra lỗi truy vấn N+1 (Task T4E7AAC).
     */
    @EntityGraph(attributePaths = {
            "user",
            "educations",
            "profileSkills",
            "profileSkills.skill",
            "projects",
            "certificates"
    })
    @Query("""
            SELECT DISTINCT p
            FROM Profile p
            LEFT JOIN FETCH p.user u
            LEFT JOIN FETCH p.educations e
            LEFT JOIN FETCH p.profileSkills ps
            LEFT JOIN FETCH ps.skill s
            LEFT JOIN FETCH p.projects pr
            LEFT JOIN FETCH p.certificates c
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    Optional<Profile> findFullProfileByUserEmail(@Param("email") String email);

    /**
     * Truy vấn gộp theo profileId dùng chung cho Trang xem trước hồ sơ và Đối tác xem hồ sơ công khai
     * (LEFT JOIN FETCH + @EntityGraph — 1 câu SQL duy nhất, không N+1).
     */
    @EntityGraph(attributePaths = {
            "user",
            "educations",
            "profileSkills",
            "profileSkills.skill",
            "projects",
            "certificates"
    })
    @Query("""
            SELECT DISTINCT p
            FROM Profile p
            LEFT JOIN FETCH p.user u
            LEFT JOIN FETCH p.educations e
            LEFT JOIN FETCH p.profileSkills ps
            LEFT JOIN FETCH ps.skill s
            LEFT JOIN FETCH p.projects pr
            LEFT JOIN FETCH p.certificates c
            WHERE p.id = :profileId
            """)
    Optional<Profile> findFullProfileById(@Param("profileId") Long profileId);
}
