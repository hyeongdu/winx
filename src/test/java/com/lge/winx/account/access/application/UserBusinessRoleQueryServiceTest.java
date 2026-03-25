package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.persistence.port.UserBusinessEligibilityQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserBusinessRoleQueryServiceTest {

    @Mock
    private UserBusinessQueryPort userBusinessQueryPort;

    @Mock
    private UserBusinessEligibilityQueryPort userBusinessEligibilityQueryPort;

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private UserBusinessRoleQueryService userBusinessRoleQueryService;

    @Test
    @DisplayName("사업별 roleCode 조회 시 현재 사용자 역할 코드를 응답한다")
    void findRoleCode_returnsResolvedRoleCode() {
        // Given
        when(userBusinessRoleResolver.findRoleCode(10L, 20L)).thenReturn(Optional.of("05"));

        // When
        Optional<String> result = userBusinessRoleQueryService.findRoleCode(10L, 20L);

        // Then
        assertThat(result).contains("05");
        verify(userBusinessRoleResolver).findRoleCode(10L, 20L);
    }

    @Test
    @DisplayName("시스템 관리자 여부 조회 시 사용자 식별자가 있으면 포트 결과를 응답한다")
    void isSystemAdmin_returnsPortResult() {
        // Given
        when(userBusinessQueryPort.isSystemAdmin(30L)).thenReturn(true);

        // When
        boolean result = userBusinessRoleQueryService.isSystemAdmin(30L);

        // Then
        assertThat(result).isTrue();
        verify(userBusinessQueryPort).isSystemAdmin(30L);
    }
}
