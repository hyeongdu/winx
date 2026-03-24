package com.lge.winx.account.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.lge.winx.account.auth.application.dto.TokenResult;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TokenRefreshServiceTest {

    @Mock
    private JwtProvider jwtProvider;

    @InjectMocks
    private TokenRefreshService tokenRefreshService;

    @Test
    @DisplayName("유효한 토큰으로 갱신 시 새 토큰 반환")
    void refresh_validToken_returnsNewTokens() {
        String oldToken = "valid.token.value";
        String userId = "1";

        when(jwtProvider.isTokenExpired(oldToken)).thenReturn(false);
        when(jwtProvider.extractUserId(oldToken)).thenReturn(userId);
        when(jwtProvider.generateToken(eq(userId), anyString()))
                .thenReturn("new.access.token", "new.refresh.token");

        TokenResult result = tokenRefreshService.refresh(oldToken);

        assertThat(result.accessToken()).isEqualTo("new.access.token");
        assertThat(result.refreshToken()).isEqualTo("new.refresh.token");
    }

    @Test
    @DisplayName("만료된 토큰이면 CustomApiException 발생")
    void refresh_expiredToken_throwsException() {
        when(jwtProvider.isTokenExpired("expired.token")).thenReturn(true);

        assertThatThrownBy(() -> tokenRefreshService.refresh("expired.token"))
                .isInstanceOf(CustomApiException.class);
    }
}
