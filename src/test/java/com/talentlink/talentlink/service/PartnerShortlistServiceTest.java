package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.dto.ShortlistCardDto;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.ShortlistItem;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.exception.BusinessException;
import com.talentlink.talentlink.exception.ResourceNotFoundException;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.ProfileSkillRepository;
import com.talentlink.talentlink.repository.ShortlistRepository;
import com.talentlink.talentlink.repository.SkillRepository;
import com.talentlink.talentlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Unit test cho PartnerShortlistService (Task T4E7AB3 — Shortlist ứng viên).
 */
@ExtendWith(MockitoExtension.class)
class PartnerShortlistServiceTest {

    @Mock
    private ShortlistRepository shortlistRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private ProfileSkillRepository profileSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private AvatarService avatarService;

    private PartnerShortlistService shortlistService;
    private User partner;
    private Profile publicProfile;

    @BeforeEach
    void setUp() {
        shortlistService = new PartnerShortlistService(
                shortlistRepository,
                userRepository,
                profileRepository,
                profileSkillRepository,
                skillRepository,
                avatarService);

        partner = new User();
        partner.setId(20L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("Đối Tác Demo");
        partner.setRole("PARTNER");

        publicProfile = new Profile();
        publicProfile.setId(101L);
        publicProfile.setUserId(10L);
        publicProfile.setApprovalStatus("APPROVED");
        publicProfile.setVisibility("PUBLIC");
        publicProfile.setOpenToWork(true);
        publicProfile.setHeadline("Java Backend Fresher");
        publicProfile.setLocation("Hà Nội");
        publicProfile.setCompletenessScore(90);
    }

    @Test
    @DisplayName("T4E7AB3-1: Thêm ứng viên Công khai vào Shortlist kèm ghi chú riêng thành công")
    void addToShortlist_PublicCandidateWithNote_SavesSuccessfully() {
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(publicProfile));
        when(shortlistRepository.existsByPartnerUserIdAndProfileId(20L, 101L)).thenReturn(false);
        when(shortlistRepository.save(any(ShortlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

        ShortlistItem saved = shortlistService.addToShortlist(
                "partner1@talentlink.demo", 101L, "  Ứng viên Spring Boot rất tiềm năng  ");

        assertNotNull(saved);
        assertEquals(20L, saved.getPartnerUserId());
        assertEquals(101L, saved.getProfileId());
        assertEquals("Ứng viên Spring Boot rất tiềm năng", saved.getPrivateNote());
        assertNotNull(saved.getCreatedAt());
        verify(shortlistRepository).save(any(ShortlistItem.class));
    }

    @Test
    @DisplayName("T4E7AB3-2: Chặn thêm trùng ứng viên đã có trong Shortlist (BusinessException)")
    void addToShortlist_DuplicateCandidate_ThrowsBusinessException() {
        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(101L)).thenReturn(Optional.of(publicProfile));
        when(shortlistRepository.existsByPartnerUserIdAndProfileId(20L, 101L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 101L, "Ghi chú thêm"));

        assertTrue(ex.getMessage().contains("Shortlist"));
        verify(shortlistRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB3-3: Chặn thêm hồ sơ KHÔNG công khai (Riêng tư/Chờ duyệt) vào Shortlist")
    void addToShortlist_NonPublicProfile_ThrowsResourceNotFound() {
        Profile draftProfile = new Profile();
        draftProfile.setId(102L);
        draftProfile.setApprovalStatus("DRAFT");
        draftProfile.setVisibility("PRIVATE");
        draftProfile.setOpenToWork(false);

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(profileRepository.findById(102L)).thenReturn(Optional.of(draftProfile));

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.addToShortlist("partner1@talentlink.demo", 102L, "Note"));
        verify(shortlistRepository, never()).save(any());
    }

    @Test
    @DisplayName("T4E7AB3-4: Cập nhật ghi chú riêng của Đối tác cho ứng viên trong Shortlist")
    void updatePrivateNote_ExistingItem_UpdatesNote() {
        ShortlistItem existing = new ShortlistItem();
        existing.setId(1L);
        existing.setPartnerUserId(20L);
        existing.setProfileId(101L);
        existing.setPrivateNote("Ghi chú cũ");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(shortlistRepository.findByPartnerUserIdAndProfileId(20L, 101L)).thenReturn(Optional.of(existing));
        when(shortlistRepository.save(any(ShortlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

        ShortlistItem updated = shortlistService.updatePrivateNote(
                "partner1@talentlink.demo", 101L, "Đã chốt phỏng vấn thứ 5");

        assertEquals("Đã chốt phỏng vấn thứ 5", updated.getPrivateNote());
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    @DisplayName("T4E7AB3-5: Bỏ ứng viên khỏi Shortlist thành công; bỏ ứng viên không tồn tại ném 404")
    void removeFromShortlist_ExistingDeletesAndMissingThrows() {
        ShortlistItem existing = new ShortlistItem();
        existing.setId(1L);
        existing.setPartnerUserId(20L);
        existing.setProfileId(101L);

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(shortlistRepository.findByPartnerUserIdAndProfileId(20L, 101L)).thenReturn(Optional.of(existing));
        when(shortlistRepository.findByPartnerUserIdAndProfileId(20L, 999L)).thenReturn(Optional.empty());

        shortlistService.removeFromShortlist("partner1@talentlink.demo", 101L);
        verify(shortlistRepository).delete(existing);

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.removeFromShortlist("partner1@talentlink.demo", 999L));
    }

    @Test
    @DisplayName("T4E7AB3-6: Trang Shortlist của tôi hỗ trợ phân trang và trả đúng thông tin kèm ghi chú riêng")
    void getMyShortlistPage_ReturnsPaginatedCardsWithPrivateNotes() {
        ShortlistItem item = new ShortlistItem();
        item.setId(5L);
        item.setPartnerUserId(20L);
        item.setProfileId(101L);
        item.setPrivateNote("Ưu tiên vòng 1");
        item.setCreatedAt(LocalDateTime.of(2026, 12, 8, 18, 0));
        item.setUpdatedAt(LocalDateTime.of(2026, 12, 8, 18, 0));

        User student = new User();
        student.setId(10L);
        student.setFullName("Nguyễn Minh Khôi");

        when(userRepository.findByEmailIgnoreCase("partner1@talentlink.demo")).thenReturn(Optional.of(partner));
        when(shortlistRepository.findByPartnerUserIdOrderByCreatedAtDescIdDesc(eq(20L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 6), 1));
        when(profileRepository.findAllById(List.of(101L))).thenReturn(List.of(publicProfile));
        when(userRepository.findAllById(List.of(10L))).thenReturn(List.of(student));
        when(profileSkillRepository.findByProfileIdIn(List.of(101L))).thenReturn(List.of());
        when(avatarService.extractInitialFromName("Nguyễn Minh Khôi")).thenReturn("K");

        Page<ShortlistCardDto> page = shortlistService.getMyShortlistPage("partner1@talentlink.demo", 0, 6);

        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        ShortlistCardDto card = page.getContent().get(0);
        assertEquals("Nguyễn Minh Khôi", card.getFullName());
        assertEquals("Ưu tiên vòng 1", card.getPrivateNote());
        assertTrue(card.isPublicProfile());
    }
}
