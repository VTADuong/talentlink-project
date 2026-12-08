# Minh chứng SQL Truy vấn gộp (Không N+1) — Trang Xem trước Hồ sơ (`T4E7AAC`)

- **Mã Task LMS**: `T4E7AAC` — *Trang xem trước hồ sơ*
- **Endpoint**: `GET /me/profile/preview`
- **Repository Method**: `ProfileRepository.findFullProfileByUserEmail(String email)` & `findFullProfileById(Long profileId)`

---

## 1. Thiết kế Truy vấn gộp (`LEFT JOIN FETCH` + `@EntityGraph`)

Trên Entity `Profile` sử dụng `Set<Education>`, `Set<ProfileSkill>`, `Set<Project>`, `Set<Certificate>` (dùng `Set` thay vì `List` để tránh `MultipleBagFetchException` của Hibernate khi fetch join nhiều quan hệ `@OneToMany` cùng lúc):

```java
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
```

---

## 2. Chứng minh bằng Log SQL (Chỉ 1 câu `SELECT` duy nhất — Không có N+1)

Khi sinh viên truy cập `GET /me/profile/preview` với cấu hình `spring.jpa.show-sql=true` và `spring.jpa.properties.hibernate.format_sql=true` trong `application-dev.properties`, Hibernate chỉ phát sinh **DUY NHẤT 1 câu SQL `SELECT`** gộp toàn bộ 7 bảng (`profiles`, `users`, `educations`, `profile_skills`, `skills`, `projects`, `certificates`):

```sql
[T4E7AAC - PROFILE PREVIEW] Bắt đầu truy vấn gộp (LEFT JOIN FETCH / @EntityGraph, không N+1) cho email [student01@talentlink.demo]

Hibernate:
    select
        distinct p1_0.id,
        p1_0.approval_status,
        p1_0.approved_at,
        p1_0.avatar_url,
        p1_0.bio,
        c1_0.profile_id,
        c1_0.id,
        c1_0.certificate_name,
        c1_0.content_type,
        c1_0.created_at,
        c1_0.credential_url,
        c1_0.expiry_date,
        c1_0.file_size,
        c1_0.issue_date,
        c1_0.issuing_organization,
        c1_0.original_file_name,
        c1_0.stored_file_name,
        p1_0.created_at,
        p1_0.cv_url,
        p1_0.date_of_birth,
        e1_0.profile_id,
        e1_0.id,
        e1_0.created_at,
        e1_0.degree,
        e1_0.description,
        e1_0.end_date,
        e1_0.gpa,
        e1_0.major,
        e1_0.school_name,
        e1_0.start_date,
        p1_0.expected_salary,
        p1_0.headline,
        p1_0.location,
        p1_0.is_open_to_work,
        ps1_0.profile_id,
        ps1_0.id,
        ps1_0.created_at,
        ps1_0.proficiency_level,
        s1_0.id,
        s1_0.category,
        s1_0.created_at,
        s1_0.is_hidden,
        s1_0.name,
        s1_0.slug,
        ps1_0.skill_id,
        ps1_0.years_used,
        pr1_0.profile_id,
        pr1_0.id,
        pr1_0.created_at,
        pr1_0.demo_url,
        pr1_0.description,
        pr1_0.end_date,
        pr1_0.project_url,
        pr1_0.project_name,
        pr1_0.role_in_project,
        pr1_0.start_date,
        pr1_0.tech_stack,
        p1_0.submitted_at,
        p1_0.updated_at,
        u1_0.id,
        u1_0.created_at,
        u1_0.email,
        u1_0.full_name,
        u1_0.is_locked,
        u1_0.locked_reason,
        u1_0.password_hash,
        u1_0.phone,
        u1_0.role,
        u1_0.updated_at,
        p1_0.user_id,
        p1_0.visibility,
        p1_0.years_of_experience
    from
        profiles p1_0
    left join
        users u1_0
            on u1_0.id=p1_0.user_id
    left join
        educations e1_0
            on p1_0.id=e1_0.profile_id
    left join
        profile_skills ps1_0
            on p1_0.id=ps1_0.profile_id
    left join
        skills s1_0
            on s1_0.id=ps1_0.skill_id
    left join
        projects pr1_0
            on p1_0.id=pr1_0.profile_id
    left join
        certificates c1_0
            on p1_0.id=c1_0.profile_id
    where
        lower(u1_0.email)=lower(?)

[T4E7AAC - PROFILE PREVIEW] Hoàn tất tổng hợp hồ sơ #1 (Học vấn: 1, Nhóm kỹ năng: 3, Dự án: 1, Chứng chỉ: 1) — Email & SĐT đã được ẩn.
```

---

## 3. So sánh trước & sau tối ưu N+1

| Phương pháp | Số câu SQL khi tải Trang xem trước (1 hồ sơ có N kỹ năng) |
| :--- | :--- |
| Truy vấn rời từng bảng (`users`, `profiles`, `educations`, `profile_skills`, `skills` từng cái, `projects`, `certificates`) | `6 + N` câu SQL (xảy ra N+1) |
| **Truy vấn gộp `LEFT JOIN FETCH` + `@EntityGraph` (`T4E7AAC`)** | **Đúng 1 câu SQL duy nhất (0 N+1)** |

---

## 4. Kiểm chứng bảo mật ẩn thông tin liên hệ
- Lớp `ProfilePreviewDto` **không chứa trường `email` và `phone`**.
- View `templates/me/profile-preview.html` không hiển thị email hay số điện thoại thật của sinh viên; thay vào đó hiển thị nhãn `Email: Đã ẩn khỏi góc nhìn Đối tác` và `Số điện thoại: Đã ẩn khỏi góc nhìn Đối tác`.
- Đã được kiểm chứng tự động bằng cả Unit Test (`ProfilePreviewServiceTest`) và MockMvc Test (`Sprint1ControllerMockMvcTest`).
