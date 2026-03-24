package com.lge.winx.account.auth.application.port;

import com.lge.winx.account.auth.application.dto.TokenResult;

public interface TokenRefreshUseCase {

    /**
     * accessToken 검증 후 새로운 access/refresh 토큰 발급
     *
     * @param accessToken 현재 발급된 accessToken
     * @return 새로 발급된 토큰
     */
    TokenResult refresh(String accessToken);
}
