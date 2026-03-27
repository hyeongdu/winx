package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class BusinessCardQueryServiceTest {

    private static final Long USER_ID = 100L;

    @Mock
    private BusinessCardQueryPort businessCardQueryPort;

    @Mock
    private UserBusinessQueryUseCase userBusinessQueryUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private AttachmentQueryUseCase attachmentQueryUseCase;

    @InjectMocks
    private BusinessCardQueryService businessCardQueryService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("관리자는 모든 활성 사업카드를 조회한다")
    void getBusinessCards_whenAdmin_returnsAllActiveBusinesses() {
        // Given
        setAuthentication(USER_ID);
        User admin = new User();
        admin.setId(USER_ID);

        NodeBusiness business = createBusiness(1L, "Alpha", false, "desc");

        when(userExistenceUseCase.findById(USER_ID)).thenReturn(Optional.of(admin));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).thenReturn(true);
        when(userBusinessQueryUseCase.getActiveUserBusinessRoleMapByUserId(USER_ID)).thenReturn(Map.of());
        when(businessCardQueryPort.findActiveBusinessesOrderByName()).thenReturn(List.of(business));
        when(attachmentQueryUseCase.findActiveRefIds(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                List.of(1L))).thenReturn(Set.of(1L));

        // When
        List<BusinessCardResponse> result = businessCardQueryService.getBusinessCards();

        // Then
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getBusinessId());
        assertEquals("Alpha", result.get(0).getBusinessName());
        assertEquals("desc", result.get(0).getDescription());
        assertTrue(result.get(0).getIsAdmin());
        assertFalse(result.get(0).getIsMyBusiness());
        assertFalse(result.get(0).getIsPmo());
        assertEquals(BusinessImageUrls.of(1L), result.get(0).getFile());
        verify(businessCardQueryPort).findActiveBusinessesOrderByName();
    }

    @Test
    @DisplayName("관리자가 아니면 공개된 활성 사업카드만 조회한다")
    void getBusinessCards_whenNonAdmin_returnsOnlyVisibleBusinesses() {
        // Given
        setAuthentication(USER_ID);
        User user = new User();
        user.setId(USER_ID);

        NodeBusiness visibleBusiness = createBusiness(2L, "Visible", false, null);

        when(userExistenceUseCase.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).thenReturn(false);
        when(userBusinessQueryUseCase.getActiveUserBusinessRoleMapByUserId(USER_ID)).thenReturn(Map.of());
        when(businessCardQueryPort.findActiveVisibleBusinessesOrderByName()).thenReturn(List.of(visibleBusiness));
        when(attachmentQueryUseCase.findActiveRefIds(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                List.of(2L))).thenReturn(Set.of());

        // When
        List<BusinessCardResponse> result = businessCardQueryService.getBusinessCards();

        // Then
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getBusinessId());
        assertFalse(result.get(0).getIsAdmin());
        assertNull(result.get(0).getFile());
        verify(businessCardQueryPort).findActiveVisibleBusinessesOrderByName();
    }

    @Test
    @DisplayName("사용자의 사업부 역할 정보에 따라 isMyBusiness 와 isPmo 를 표시한다")
    void getBusinessCards_whenUserHasBusinessRole_marksMyBusinessAndPmoFlags() {
        // Given
        setAuthentication(USER_ID);
        User user = new User();
        user.setId(USER_ID);

        NodeBusiness pmoBusiness = createBusiness(10L, "Pmo Biz", false, null);
        NodeBusiness ownerBusiness = createBusiness(20L, "Owner Biz", false, null);

        Map<Long, UserBusinessRoleDto> roleMap = Map.of(
                10L, new UserBusinessRoleDto(10L, Role.PMO.getCode()),
                20L, new UserBusinessRoleDto(20L, Role.MEASURE_OWNER.getCode()));

        when(userExistenceUseCase.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).thenReturn(false);
        when(userBusinessQueryUseCase.getActiveUserBusinessRoleMapByUserId(USER_ID)).thenReturn(roleMap);
        when(businessCardQueryPort.findActiveVisibleBusinessesOrderByName())
                .thenReturn(List.of(pmoBusiness, ownerBusiness));
        when(attachmentQueryUseCase.findActiveRefIds(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                List.of(10L, 20L))).thenReturn(Set.of());

        // When
        List<BusinessCardResponse> result = businessCardQueryService.getBusinessCards();

        // Then
        assertEquals(2, result.size());
        assertTrue(result.get(0).getIsMyBusiness());
        assertTrue(result.get(0).getIsPmo());
        assertTrue(result.get(1).getIsMyBusiness());
        assertFalse(result.get(1).getIsPmo());
    }

    @Test
    @DisplayName("GUEST_USER_ID (0L) 인 경우 권한 확인 없이 공개된 사업카드만 조회한다")
    void getBusinessCards_whenGuest_returnsOnlyVisibleBusinesses() {
        // Given
        Long guestUserId = 0L;
        setAuthentication(guestUserId);

        NodeBusiness visibleBusiness = createBusiness(3L, "Guest Visible", false, "guest desc");

        when(businessCardQueryPort.findActiveVisibleBusinessesOrderByName()).thenReturn(List.of(visibleBusiness));
        // userExistenceUseCase, userBusinessRoleQueryUseCase, userBusinessQueryUseCase should NOT be called.
        when(attachmentQueryUseCase.findActiveRefIds(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                List.of(3L))).thenReturn(Set.of());

        // When
        List<BusinessCardResponse> result = businessCardQueryService.getBusinessCards();

        // Then
        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).getBusinessId());
        assertFalse(result.get(0).getIsAdmin());
        assertFalse(result.get(0).getIsMyBusiness());
        assertFalse(result.get(0).getIsPmo());
        assertNull(result.get(0).getFile());

        verify(businessCardQueryPort).findActiveVisibleBusinessesOrderByName();
        verify(userExistenceUseCase, never()).findById(any());
        verify(userBusinessRoleQueryUseCase, never()).isSystemAdmin(any());
        verify(userBusinessQueryUseCase, never()).getActiveUserBusinessRoleMapByUserId(any());
    }

    private void setAuthentication(Long userId) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(String.valueOf(userId), "N/A"));
    }

    private NodeBusiness createBusiness(Long id, String name, Boolean isHidden, String description) {
        NodeBusiness business = new NodeBusiness();
        business.setId(id);
        business.setName(name);
        business.setIsHidden(isHidden);
        business.setDescription(description);
        return business;
    }
}
