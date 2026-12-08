package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.CandidateCardDto;
import com.talentlink.talentlink.dto.CandidateSearchFilterDto;
import com.talentlink.talentlink.dto.ProfilePreviewDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ProfileSkill;
import com.talentlink.talentlink.entity.Skill;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * Unit Test cho Trang tìm ứng viên Công khai bằng JPA Specification (/partner/candidates — Task T4E7AB1).
 */
@ExtendWith(MockitoExtension.class)
class PartnerCandidateSearchServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileSkillRepository profileSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private AvatarService avatarService;

    @Mock
    private ProfilePreviewService profilePreviewService;

    @InjectMocks
    private PartnerCandidateSearchService candidateSearchService;

    @Test
    @DisplayName("T4E7AB1-1: Tìm ứng viên bằng Specification và sắp xếp theo mức hoàn thiện (completenessScore DESC)")
    @SuppressWarnings("unchecked")
    void searchPublicCandidates_SortByCompleteness_PassesCompletenessSortAndMapsCandidateCards() {
        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setKeyword("Java");
        filter.setLocation("Hà Nội");
        filter.setSkillIds(List.of(1L, 3L));
        filter.setMinLevel(3);
        filter.setSortBy("completeness");
        filter.setPage(0);
        filter.setSize(6);

        Profile p = new Profile();
        p.setId(10L);
        p.setUserId(100L);
        p.setHeadline("Java Backend Fresher");
        p.setLocation("Hà Nội");
        p.setBio("Sinh viên CNTT đam mê Spring Boot.");
        p.setCompletenessScore(90);
        p.setApprovalStatus("APPROVED");
        p.setVisibility("PUBLIC");
        p.setOpenToWork(true);
        p.setUpdatedAt(LocalDateTime.now());

        User u = new User();
        u.setId(100L);
        u.setFullName("Vũ Thị Ánh Dương");

        ProfileSkill ps = new ProfileSkill();
        ps.setId(1L);
        ps.setProfileId(10L);
        ps.setSkillId(1L);
        ps.setProficiencyLevel(4);

        Skill javaSkill = new Skill();
        javaSkill.setId(1L);
        javaSkill.setName("Java");
        javaSkill.setCategory("Ngôn ngữ");

        when(profileRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(p)));
        when(userRepository.findAllById(List.of(100L))).thenReturn(List.of(u));
        when(profileSkillRepository.findByProfileIdIn(List.of(10L))).thenReturn(List.of(ps));
        when(skillRepository.findAllById(List.of(1L))).thenReturn(List.of(javaSkill));
        when(avatarService.extractInitialFromName("Vũ Thị Ánh Dương")).thenReturn("D");

        Page<CandidateCardDto> result = candidateSearchService.searchPublicCandidates(filter);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(profileRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Sort usedSort = pageableCaptor.getValue().getSort();
        assertNotNull(usedSort.getOrderFor("completenessScore"));
        assertEquals(Sort.Direction.DESC, usedSort.getOrderFor("completenessScore").getDirection());

        assertEquals(1, result.getContent().size());
        CandidateCardDto card = result.getContent().get(0);
        assertEquals("Vũ Thị Ánh Dương", card.getFullName());
        assertEquals(90, card.getCompletenessScore());
        assertEquals(1, card.getSkills().size());
        assertEquals("Java", card.getSkills().get(0).getSkillName());
    }

    @Test
    @DisplayName("T4E7AB1-2: Sắp xếp mặc định theo mới cập nhật (updatedAt DESC)")
    void resolveSort_DefaultUpdated_SortsByUpdatedAtDesc() {
        Sort sort = candidateSearchService.resolveSort("updated");
        assertNotNull(sort.getOrderFor("updatedAt"));
        assertEquals(Sort.Direction.DESC, sort.getOrderFor("updatedAt").getDirection());
    }

    @Test
    @DisplayName("T4E7AB1-3: Xem chi tiết ứng viên Công khai thành công khi APPROVED + PUBLIC + openToWork")
    void getPublicCandidateDetail_ApprovedPublicProfile_ReturnsPreviewDto() {
        ProfilePreviewDto publicPreview = new ProfilePreviewDto(
                10L, "Sinh Viên Công Khai", null, "K", null,
                "Java Backend", "Hà Nội", "Bio", 0,
                "PUBLIC", true, "APPROVED",
                Collections.emptyList(), Collections.emptyMap(),
                Collections.emptyList(), Collections.emptyList()
        );
        when(profilePreviewService.getProfilePreviewById(10L)).thenReturn(publicPreview);

        ProfilePreviewDto result = candidateSearchService.getPublicCandidateDetail(10L);
        assertEquals("Sinh Viên Công Khai", result.getFullName());
    }

    @Test
    @DisplayName("T4E7AB1-4: Chặn Đối tác xem chi tiết hồ sơ Riêng tư hoặc Chờ duyệt (chỉ cho hồ sơ Công khai)")
    void getPublicCandidateDetail_PrivateOrPendingProfile_ThrowsResourceNotFound() {
        ProfilePreviewDto privatePreview = new ProfilePreviewDto(
                11L, "Sinh Viên Riêng Tư", null, "T", null,
                "Java Backend", "Hà Nội", "Bio", 0,
                "PRIVATE", false, "PENDING",
                Collections.emptyList(), Collections.emptyMap(),
                Collections.emptyList(), Collections.emptyList()
        );
        when(profilePreviewService.getProfilePreviewById(11L)).thenReturn(privatePreview);

        assertThrows(ResourceNotFoundException.class,
                () -> candidateSearchService.getPublicCandidateDetail(11L));
    }

    @Test
    @DisplayName("T4E7AB1-5: DTO lọc giữ trạng thái nhiều kỹ năng và chuẩn hóa minLevel trong khoảng 1–5")
    void filterDto_PreservesMultiSkillSelectionAndBoundsMinLevel() {
        CandidateSearchFilterDto filter = new CandidateSearchFilterDto();
        filter.setSkillIds(List.of(1L, 3L, 5L));
        filter.setMinLevel(9); // vượt quá 5 -> tự chuẩn hóa về 5

        assertTrue(filter.hasSkillSelected(1L));
        assertTrue(filter.hasSkillSelected(3L));
        assertEquals(5, filter.getMinLevel());
        assertTrue(filter.hasAnyFilter());
    }
}
