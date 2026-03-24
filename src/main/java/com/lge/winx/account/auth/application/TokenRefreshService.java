package com.lge.winx.account.auth.application;

import com.lge.winx.account.auth.application.dto.TokenResult;
import com.lge.winx.account.auth.application.port.TokenRefreshUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenRefreshService implements TokenRefreshUseCase {

    private final JwtProvider jwtProvider;

    @Override
    public TokenResult refresh(String refreshToken) {
        if (jwtProvider.isTokenExpired(refreshToken)) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }

        String userId = jwtProvider.extractUserId(refreshToken);
        String sessionId = UUID.randomUUID().toString();

        String newAccessToken = jwtProvider.generateToken(userId, sessionId);
        String newRefreshToken = jwtProvider.generateRefreshToken(userId, sessionId);

        log.info("[TokenRefresh] Token refreshed for userId: {}", userId);
        return new TokenResult(newAccessToken, newRefreshToken);
    }
}
