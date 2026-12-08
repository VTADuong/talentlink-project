package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.Certificate;
import com.talentlink.talentlink.entity.Education;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.Project;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.ProfileRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit Test (JUnit 5 + Mockito) cho Trang xem trước hồ sơ (Task T4E7AAC):
 * - Đảm bảo gọi DUY NHẤT 1 truy vấn gộp findFullProfileByUserEmail (LEFT JOIN FETCH / @EntityGraph), không N+1.
 * - Đảm bảo DTO xem trước có đầy đủ thông tin, học vấn, kỹ năng theo nhóm, dự án, chứng chỉ và ẩn email/SĐT.
 */
@ExtendWith(MockitoExtension.class)
class ProfilePreviewServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private MyProfileService myProfileService;

    @Mock
    private AvatarService avatarService;

    @InjectMocks
    private ProfilePreviewService profilePreviewService;

    @Test
    @DisplayName("T4E7AAC-1: Tải trang xem trước bằng 1 truy vấn gộp duy nhất (không N+1), đủ 5 khối dữ liệu")
    void getMyProfilePreview_SingleFetchJoinQuery_PopulatesAllSectionsWithoutNPlusOne() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Vũ Thị Ánh Dương");
        user.setEmail("secret.student@talentlink.demo");
        user.setPhone("0988123456");

        Education edu = new Education();
        edu.setId(10L);
        edu.setSchoolName("Đại học Công Nghệ");
        edu.setMajor("Kỹ thuật Phần mềm");
        edu.setStartDate(LocalDate.of(2022, 9, 1));
        edu.setGpa(new BigDecimal("3.75"));

        Skill javaSkill = new Skill();
        javaSkill.setId(1L);
        javaSkill.setName("Java");
        javaSkill.setCategory("Ngôn ngữ");

        Skill springSkill = new Skill();
        springSkill.setId(2L);
        springSkill.setName("Spring Boot");
        springSkill.setCategory("Framework");

        ProfileSkill ps1 = new ProfileSkill();
        ps1.setId(100L);
        ps1.setSkillId(1L);
        ps1.setSkill(javaSkill);
        ps1.setProficiencyLevel(5);

        ProfileSkill ps2 = new ProfileSkill();
        ps2.setId(101L);
        ps2.setSkillId(2L);
        ps2.setSkill(springSkill);
        ps2.setProficiencyLevel(4);

        Project project = new Project();
        project.setId(20L);
        project.setProjectName("TalentLink Platform");
        project.setRoleInProject("Backend Developer");
        project.setGithubUrl("https://github.com/demo/talentlink");
        project.setCreatedAt(LocalDateTime.now());

        Certificate cert = new Certificate();
        cert.setId(30L);
        cert.setCertificateName("Oracle Java 17");
        cert.setIssuingOrganization("Oracle");
        cert.setIssueDate(LocalDate.of(2025, 10, 1));

        Profile profile = new Profile();
        profile.setId(1L);
        profile.setUserId(1L);
        profile.setUser(user);
        profile.setHeadline("Java Backend Fresher");
        profile.setLocation("Hà Nội");
        profile.setBio("Đam mê phát triển hệ thống Spring Boot.");
        profile.setVisibility("PRIVATE");
        profile.setOpenToWork(false);
        profile.setEducations(new LinkedHashSet<>(Set.of(edu)));
        profile.setProfileSkills(new LinkedHashSet<>(Set.of(ps1, ps2)));
        profile.setProjects(new LinkedHashSet<>(Set.of(project)));
        profile.setCertificates(new LinkedHashSet<>(Set.of(cert)));

        when(profileRepository.findFullProfileByUserEmail("secret.student@talentlink.demo"))
                .thenReturn(Optional.of(profile));
        when(avatarService.extractInitialFromName("Vũ Thị Ánh Dương")).thenReturn("D");

        ProfilePreviewDto dto = profilePreviewService.getMyProfilePreview("secret.student@talentlink.demo");

        // Xác nhận chỉ gọi đúng 1 truy vấn gộp duy nhất (không N+1)
        verify(profileRepository, times(1)).findFullProfileByUserEmail("secret.student@talentlink.demo");
        verifyNoInteractions(myProfileService);

        assertNotNull(dto);
        assertEquals("Vũ Thị Ánh Dương", dto.getFullName());
        assertEquals("D", dto.getAvatarInitial());
        assertEquals("Java Backend Fresher", dto.getDesiredPosition());
        assertEquals(1, dto.getEducations().size());
        assertEquals(2, dto.getGroupedSkills().size());
        assertTrue(dto.getGroupedSkills().containsKey("Ngôn ngữ"));
        assertTrue(dto.getGroupedSkills().containsKey("Framework"));
        assertEquals(1, dto.getProjects().size());
        assertEquals(1, dto.getCertificates().size());
    }

    @Test
    @DisplayName("T4E7AAC-2: DTO xem trước hồ sơ tuyệt đối không chứa trường email và số điện thoại")
    void profilePreviewDto_DoesNotExposeEmailOrPhoneFields() {
        Field[] fields = ProfilePreviewDto.class.getDeclaredFields();
        boolean hasEmailField = Arrays.stream(fields)
                .anyMatch(f -> f.getName().toLowerCase().contains("email"));
        boolean hasPhoneField = Arrays.stream(fields)
                .anyMatch(f -> f.getName().toLowerCase().contains("phone"));

        assertFalse(hasEmailField, "ProfilePreviewDto không được chứa trường email");
        assertFalse(hasPhoneField, "ProfilePreviewDto không được chứa trường phone");
    }
}
