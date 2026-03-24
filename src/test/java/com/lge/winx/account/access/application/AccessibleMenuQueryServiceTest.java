package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.AccessibleMenuDto;
import com.lge.winx.account.access.application.dto.AccessibleMenuTreeDto;
import com.lge.winx.account.access.persistence.port.MenuAccessQueryPort;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccessibleMenuQueryServiceTest {

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @Mock
    private MenuAccessQueryPort menuAccessQueryPort;

    @InjectMocks
    private AccessibleMenuQueryService accessibleMenuQueryService;

    @Test
    @DisplayName("접근 가능 메뉴 조회 시 역할 기준 메뉴를 트리 구조로 응답한다")
    void getAccessibleMenuTree_returnsAccessibleMenusAsTree() {
        // Given
        when(userBusinessRoleResolver.getRoleCodeOrThrow(10L, 20L)).thenReturn("05");
        when(menuAccessQueryPort.findAccessibleMenusByRoleCode("05")).thenReturn(List.of(
                new AccessibleMenuDto("DASHBOARD", "Dashboard", null, 1),
                new AccessibleMenuDto("PROGRESS", "Progress View", "DASHBOARD", 2),
                new AccessibleMenuDto("TARGET", "Target View", "DASHBOARD", 2)));

        // When
        List<AccessibleMenuTreeDto> result = accessibleMenuQueryService.getAccessibleMenuTree(10L, 20L);

        // Then
        assertThat(result).hasSize(1);
        AccessibleMenuTreeDto root = result.get(0);
        assertThat(root.getCode()).isEqualTo("DASHBOARD");
        assertThat(root.getChildren())
                .extracting(AccessibleMenuTreeDto::getCode)
                .containsExactly("PROGRESS", "TARGET");
        verify(userBusinessRoleResolver).getRoleCodeOrThrow(10L, 20L);
        verify(menuAccessQueryPort).findAccessibleMenusByRoleCode("05");
    }

    @Test
    @DisplayName("접근 가능 메뉴 조회 시 상위 메뉴가 없으면 루트 메뉴로 응답한다")
    void getAccessibleMenuTree_returnsMenuAsRootWhenParentIsMissing() {
        // Given
        when(userBusinessRoleResolver.getRoleCodeOrThrow(11L, 21L)).thenReturn("06");
        when(menuAccessQueryPort.findAccessibleMenusByRoleCode("06")).thenReturn(List.of(
                new AccessibleMenuDto("ORPHAN", "Orphan Menu", "MISSING", 2)));

        // When
        List<AccessibleMenuTreeDto> result = accessibleMenuQueryService.getAccessibleMenuTree(11L, 21L);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCode()).isEqualTo("ORPHAN");
        assertThat(result.get(0).getChildren()).isEmpty();
        verify(userBusinessRoleResolver).getRoleCodeOrThrow(11L, 21L);
        verify(menuAccessQueryPort).findAccessibleMenusByRoleCode("06");
    }
}
